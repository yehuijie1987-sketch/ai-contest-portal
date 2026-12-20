package com.ruoyi.contest.controller.admin;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.mapper.RegistrationMapper;
import com.ruoyi.contest.service.ContestService;
import com.ruoyi.contest.service.RegistrationImportService;
import static com.ruoyi.contest.tenant.SchoolContext.*;

/** 当前学校、赛事由 SchoolFilter 确定，SchoolAdminAspect 校验管理范围。 */
@RestController
@RequestMapping("/contest/registration")
public class RegistrationController extends BaseController {
    @Autowired private RegistrationMapper mapper;
    @Autowired private com.ruoyi.contest.service.TeamService teams;

    @Autowired private com.ruoyi.contest.service.RosterService roster;
    @Autowired private com.ruoyi.contest.service.InitialCredentialService initialCredentials;
    public record Decision(boolean accept,String note) {}
    public record RuleInput(int min,int max,int works,int edit,com.ruoyi.contest.service.RosterService.Policy policy) {}

    @PreAuthorize("@ss.hasPermi('contest:registration:list')")
    @GetMapping("/applications")
    public AjaxResult applications() { return success(roster.history()); }

    @PreAuthorize("@ss.hasPermi('contest:registration:edit')")
    @PostMapping("/applications/{id}")
    public AjaxResult decide(@PathVariable Long id,@RequestBody Decision d) {
        roster.decide(id,d.accept(),d.note());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:export')")
    @Log(title="导出随机初始密码",businessType=BusinessType.EXPORT,isSaveRequestData=false,isSaveResponseData=false)
    @PostMapping("/credentials/export")
    public void exportCredentials(HttpServletResponse response) throws IOException {
        var file=initialCredentials.export();
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition","attachment; filename=initial-accounts.xlsx");
        response.setHeader("Cache-Control","no-store");
        response.getOutputStream().write(file.content());
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:import')")
    @Log(title="重新生成初始密码",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    @PostMapping("/credentials/{userId}")
    public AjaxResult regenerateCredential(@PathVariable Long userId) {
        initialCredentials.regenerate(userId);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:import')")
    @PostMapping("/activation/{id}")
    public AjaxResult issue(@PathVariable Long id) { return success().put("key",roster.issue(id)); }

    @PreAuthorize("@ss.hasPermi('contest:registration:edit')")
    @PutMapping("/rules")
    public AjaxResult rules(@RequestBody RuleInput r) {
        roster.configure(new com.ruoyi.contest.service.TeamService.Rules(r.min(),r.max(),r.works(),r.edit()),r.policy());
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:edit')")
    @Log(title="团队调整",businessType=BusinessType.UPDATE)
    @PostMapping("/team/{id}/{action}")
    public AjaxResult manage(@PathVariable Long id,@PathVariable String action,@RequestBody ContestConfirm input) {
        if (!Set.of("transfer","remove","quit","rename","clear").contains(action)) return error("操作无效");
        teams.change(id,action,input,true);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:list')")
    @GetMapping("/teams")
    public TableDataInfo teams(String keyword,String source,String status) {
        startPage();
        return getDataTable(mapper.teams(getSchoolId(),getContestId(),keyword,source,status));
    }
    @Autowired private RegistrationImportService importer;
    @Autowired private ContestService contest;

    @PreAuthorize("@ss.hasPermi('contest:registration:list')")
    @GetMapping("/summary")
    public AjaxResult summary() {
        Map<String,Object> info = contest.registrationInfo();
        info.put("policy",roster.policy());
        info.put("events", mapper.events(getUserId(), getLoginUser().getUser().isAdmin()));
        info.put("schoolCode",getSchoolCode());
        info.put("contestCode",getContestCode());
        info.put("pendingCredentials",initialCredentials.pendingCount());
        info.putAll(mapper.counts(getSchoolId(),getContestId()));
        return success(info);
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:edit')")
    @Log(title="报名方式", businessType=BusinessType.UPDATE)
    @PutMapping("/mode")
    public AjaxResult mode(@RequestBody Map<String,String> body) {
        String mode = body.getOrDefault("mode", "");
        if (!"self".equals(mode) && !"import".equals(mode) && !"both".equals(mode)) return error("报名方式无效");
        return toAjax(mapper.changeMode(getSchoolId(),getContestId(),mode));
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:list')")
    @GetMapping("/list")
    public TableDataInfo list(String keyword, String source, String status) {
        startPage();
        return getDataTable(mapper.list(getSchoolId(),getContestId(),keyword,source,status));
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:import')")
    @Log(title="导入报名名单", businessType=BusinessType.IMPORT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/import")
    public AjaxResult importRoster(@RequestParam("file") MultipartFile file) {
        return success(importer.read(file));
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:import')")
    @Log(title="团队补录",businessType=BusinessType.IMPORT,isSaveRequestData=false)
    @PostMapping("/supplement/{id}")
    public AjaxResult supplement(@PathVariable Long id,@RequestBody ContestConfirm input) {
        importer.supplement(id,input);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:import')")
    @PostMapping("/preview")
    public AjaxResult preview(@RequestParam("file") MultipartFile file) {
        return success(importer.read(file,true));
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:list')")
    @GetMapping("/history")
    public AjaxResult history() {
        return success(mapper.history(getSchoolId(),getContestId()));
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:import')")
    @PostMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        write(response, null);
    }

    @PreAuthorize("@ss.hasPermi('contest:registration:export')")
    @Log(title="导出报名名单", businessType=BusinessType.EXPORT, isSaveRequestData=false)
    @PostMapping("/export")
    public void export(HttpServletResponse response, String keyword, String source, String status) throws IOException {
        write(response, mapper.list(getSchoolId(),getContestId(),keyword,source,status));
    }

    private void write(HttpServletResponse response, List<ContestConfirm> roster) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=registration.xlsx");
        try (SXSSFWorkbook book = new SXSSFWorkbook()) {
            Sheet sheet = book.createSheet("报名名单");
            List<String> columns = new ArrayList<>(List.of(RegistrationImportService.TEAM_COLUMNS));
            if (roster != null) columns.addAll(List.of("学院","手机号","报名来源","报名状态","报名时间"));
            CellStyle text = book.createCellStyle();
            text.setDataFormat(book.createDataFormat().getFormat("@"));
            Row header = sheet.createRow(0);
            for (int i=0; i<columns.size(); i++) {
                sheet.setColumnWidth(i, 24*256);
                sheet.setDefaultColumnStyle(i, text);
                header.createCell(i).setCellValue(columns.get(i));
            }
            sheet.createFreezePane(0,1);
            if (roster != null) {
                SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                int number = 0;
                for (ContestConfirm c : roster) {
                    Row row = sheet.createRow(++number);
                    String[] values = {c.teamName,c.realName,c.studentNo,c.userId.equals(c.leaderId)?"是":"否",c.userName,c.college,c.phone,
                        "import".equals(c.source) ? "名单导入" : "自主报名", "0".equals(c.confirmStatus) ? "已报名" : "已退赛",
                        c.confirmTime == null ? "" : fmt.format(c.confirmTime)};
                    for (int i=0; i<values.length; i++) row.createCell(i).setCellValue(values[i]);
                }
            }
            book.write(response.getOutputStream());
        }
    }
}
