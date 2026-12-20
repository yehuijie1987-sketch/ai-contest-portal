package com.ruoyi.contest.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionCallback;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.mapper.RegistrationMapper;
import com.ruoyi.contest.mapper.ContestConfirmMapper;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.ISysConfigService;

@ExtendWith(MockitoExtension.class)
class RegistrationTest {
    @Mock TeamService teams;
    @Mock RegistrationMapper registration;
    @Mock ContestConfirmMapper confirms;
    @Mock ISysUserService users;
    @Mock ISysConfigService config;
    @Mock TransactionTemplate tx;
    @Mock SchoolAccountService schoolAccounts;
    @Mock InitialCredentialService initialCredentials;
    @InjectMocks RegistrationImportService importer;
    @Spy @InjectMocks ContestService contest;

    private SysUser student(long id,String login) {
        SysUser user=new SysUser();user.setUserId(id);user.setUserName(login);user.setStatus("0");
        SysRole role=new SysRole();role.setRoleId(5L);user.setRoles(List.of(role));return user;
    }

    @Test void importOnlyRejectsSelfAndImportedIdentityCannotBeChanged() {
        try (var security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getUserId).thenReturn(7L);
            doReturn(true).when(contest).stageActive("register");
            when(registration.mode(1L,1L)).thenReturn("import","both");
            ContestConfirm input = new ContestConfirm();
            input.studentNo = "007";
            input.realName = "示例";
            assertThrows(ServiceException.class, () -> contest.confirm(input));
            ContestConfirm imported = new ContestConfirm();
            imported.source = "import";
            imported.confirmStatus = "0";
            when(confirms.selectByUserId(7L)).thenReturn(imported);
            assertThrows(ServiceException.class, () -> contest.confirm(input));
            verify(confirms, never()).update(any());
        }
    }

    @Test void selfOnlyRejectsFileBeforeProcessing() {
        when(registration.mode(1L,1L)).thenReturn("self");
        assertThrows(ServiceException.class, () -> importer.read(new MockMultipartFile("file", new byte[0])));
        verifyNoInteractions(users, confirms);
    }

    @Test void withdrawnIsNotEligible() {
        ContestConfirm entry = new ContestConfirm();
        entry.confirmStatus = "1";
        when(confirms.selectByUserId(7L)).thenReturn(entry);
        assertThrows(ServiceException.class, () -> contest.requireConfirmed(7L));
    }

    @Test void mixedFileCreatesOnlyBlankAccountsAndPreservesRowNumbers() throws Exception {
        when(registration.mode(1L,1L)).thenReturn("both");
        when(registration.studentRole()).thenReturn(5L);
        when(tx.execute(any())).thenAnswer(i -> i.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        SysUser existing = new SysUser();
        existing.setUserName("student");
        existing.setStatus("0");
        existing.setUserId(7L);
        SysRole team = new SysRole();
        team.setRoleId(5L);
        existing.setRoles(List.of(team));
        when(schoolAccounts.findExisting("student")).thenReturn(existing);
        when(schoolAccounts.create("新建","008","",5L,null)).thenReturn(new SchoolAccountService.Account(student(8L,"s1_008"),true));
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet();
            int n = 0;
            for (String[] fields : List.of(RegistrationImportService.COLUMNS, new String[]{"student","已有","007"},
                    new String[]{"","新建","008"}, new String[]{"unknown","未知","009"})) {
                var row = sheet.createRow(n++);
                for (int i=0;i<fields.length;i++) row.createCell(i).setCellValue(fields[i]);
            }
            book.write(data);
        }
        try (var security = mockStatic(SecurityUtils.class)) {
            Map<String,Object> result = importer.read(new MockMultipartFile("file",data.toByteArray()));
            assertEquals(2, result.get("imported"));
            assertEquals(1, result.get("created"));
            assertEquals(4, ((Map<?,?>)((List<?>)result.get("errors")).get(0)).get("row"));
            verify(schoolAccounts).create("新建","008","",5L,null);
            verify(confirms).insert(argThat(c -> c.userId == 7L && "007".equals(c.studentNo) && "import".equals(c.source)));
            verify(users,never()).updateUser(any());
        }
    }

    private MockMultipartFile teamSheet(String... flags) throws Exception {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        try (var book = new XSSFWorkbook()) {
            var sheet = book.createSheet();
            var header = sheet.createRow(0);
            for (int i=0; i<4; i++) header.createCell(i).setCellValue(RegistrationImportService.TEAM_COLUMNS[i]);
            for (int i=0; i<flags.length; i++) {
                var row = sheet.createRow(i+1);
                if (i==0) row.createCell(0).setCellValue("测试队");
                row.createCell(1).setCellValue("学生"+i);
                row.createCell(2).setCellValue("00"+i);
                row.createCell(3).setCellValue(flags[i]);
            }
            book.write(data);
        }
        return new MockMultipartFile("file",data.toByteArray());
    }

    @Test void missingOrDuplicateLeaderRejectsWholeTeam() throws Exception {
        when(registration.mode(1L,1L)).thenReturn("both");
        when(teams.rules()).thenReturn(new TeamService.Rules(1,5,1,1));
        for (String flag : List.of("是","否")) {
            var result=importer.read(teamSheet(flag,flag),true);
            assertEquals(0,result.get("teams"));
            assertEquals(1,((List<?>)result.get("errors")).size());
        }
        verifyNoInteractions(users,confirms,tx);
    }

    @Test void previewDoesNotCreateAccountsAndNonFirstLeaderOwnsTeam() throws Exception {
        when(registration.mode(1L,1L)).thenReturn("both");
        when(registration.studentRole()).thenReturn(5L);
        when(teams.rules()).thenReturn(new TeamService.Rules(1,5,1,1));
        when(tx.execute(any())).thenAnswer(i -> i.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        var sheet=teamSheet("否","是");
        assertEquals(2,importer.read(sheet,true).get("created"));
        verifyNoInteractions(users);
        verify(confirms,never()).insert(any());
        when(schoolAccounts.create("学生0","000","",5L,89L)).thenReturn(new SchoolAccountService.Account(student(11L,"s1_000"),true));
        when(schoolAccounts.create("学生1","001","",5L,null)).thenReturn(new SchoolAccountService.Account(student(10L,"s1_001"),true));
        when(teams.create("测试队",10L)).thenReturn(89L);
        try (var security=mockStatic(SecurityUtils.class)) {
            var result=importer.read(sheet);
            assertEquals(1,result.get("teams"));
            assertEquals(2,result.get("imported"));
            verify(confirms,times(2)).insert(argThat(c -> c.teamId==89L));
        }
    }

    @Test void registrationAndSubmissionWindowsAreIndependent() {
        doReturn(true).when(contest).stageActive("register");
        doReturn(false,true).when(contest).stageActive("submit");
        assertTrue(contest.stageActive("register"));
        assertThrows(ServiceException.class, contest::requireSubmissionPeriod);
        assertDoesNotThrow(contest::requireSubmissionPeriod);
    }
}
