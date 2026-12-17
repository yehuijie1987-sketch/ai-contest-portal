package com.ruoyi.contest.service;

import java.io.InputStream;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.ContestConfirm;
import com.ruoyi.contest.mapper.ContestConfirmMapper;
import com.ruoyi.contest.mapper.RegistrationMapper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysUserService;
import static com.ruoyi.contest.tenant.SchoolContext.*;

@Service
public class RegistrationImportService {
    public static final String[] COLUMNS = {"登录账号", "真实姓名", "学号/工号", "学院", "手机号"};
    @Autowired private RegistrationMapper registration;
    @Autowired private ContestConfirmMapper confirms;
    @Autowired private ISysUserService users;
    @Autowired private ISysConfigService config;
    @Autowired private TransactionTemplate transaction;

    private void checkMode() {
        String mode = registration.mode(getSchoolId(), getContestId());
        if (!"import".equals(mode) && !"both".equals(mode)) throw new ServiceException("本场赛事未开放名单导入");
    }

    public Map<String,Object> read(MultipartFile file) {
        checkMode();
        if (file.isEmpty() || file.getSize() > 5 * 1024 * 1024) throw new ServiceException("请上传非空 Excel 文件，最大5 MB");
        Long role = registration.studentRole();
        if (role == null) throw new ServiceException("请先启用参赛队伍角色");
        String password = config.selectConfigByKey("sys.user.initPassword");
        List<Map<String,Object>> errors = new ArrayList<>();
        int imported = 0, created = 0;
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getLastRowNum() > 1000) throw new ServiceException("每批最多1000行，请拆分后导入");
            DataFormatter fmt = new DataFormatter();
            Row header = sheet.getRow(0);
            for (int i=0; i<COLUMNS.length; i++) {
                if (header == null || !COLUMNS[i].equals(fmt.formatCellValue(header.getCell(i)).strip()))
                    throw new ServiceException("表头不匹配，请使用报名名单模板，保留列名及顺序");
            }
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue;
                try {
                    String[] values = new String[COLUMNS.length];
                    for (int i=0; i<values.length; i++) {
                        Cell cell = row.getCell(i);
                        if (cell != null && (cell.getCellType() == CellType.FORMULA || cell.getCellType() == CellType.ERROR))
                            throw new ServiceException(COLUMNS[i] + "请填写文本，不能使用公式或错误值");
                        values[i] = fmt.formatCellValue(cell).strip();
                    }
                    if (Arrays.stream(values).allMatch(String::isEmpty)) continue;
                    boolean added = transaction.execute(status -> add(values, role, password));
                    if (added) created++;
                    imported++;
                } catch (ServiceException e) {
                    errors.add(Map.of("row", row.getRowNum()+1, "reason", e.getMessage()));
                } catch (DuplicateKeyException e) {
                    errors.add(Map.of("row", row.getRowNum()+1, "reason", "账号或学号重复"));
                }
            }
        } catch (java.io.IOException | IllegalArgumentException e) {
            throw new ServiceException("Excel 文件无法读取，请使用下载的模板");
        }
        if (imported == 0 && errors.isEmpty()) throw new ServiceException("模板中没有报名数据");
        return Map.of("imported", imported, "created", created, "errors", errors);
    }

    // 每行独立事务，账号、角色与报名记录同时生效或回滚。
    private boolean add(String[] values, Long role, String password) {
        checkMode();
        ContestConfirm entry = new ContestConfirm();
        entry.realName = values[1];
        entry.studentNo = values[2];
        entry.college = values[3];
        entry.phone = values[4];
        entry.source = "import";
        ContestService.validateEntry(entry);
        if (confirms.selectByStudentNo(entry.studentNo) != null) throw new ServiceException("本赛事已有该学号的报名或退赛记录");
        String login = values[0];
        boolean create = login.isEmpty();
        SysUser user;
        if (create) {
            if (password == null || password.isBlank() || password.length() < 5 || password.length() > 20)
                throw new ServiceException("请先设置有效的系统初始密码");
            String account = "s" + getSchoolId() + "_" + entry.studentNo;
            if (!account.matches("[a-zA-Z0-9_.-]{2,20}")) account = "s" + UUID.randomUUID().toString().replace("-", "").substring(0,16);
            if (registration.accounts(account) != 0) throw new ServiceException("自动生成的账号已存在，请核实后明确填写登录账号");
            user = new SysUser();
            user.setUserName(account);
            user.setNickName(entry.realName.substring(0,Math.min(30,entry.realName.length())));
            user.setStatus("0");
            user.setCreateBy(SecurityUtils.getUsername());
            user.setPassword(SecurityUtils.encryptPassword(password));
            user.setRoleIds(new Long[]{role});
            users.insertUser(user);
        } else {
            if (registration.accounts(login) != 1) throw new ServiceException("登录账号不存在或不唯一，新建账号请留空");
            user = users.selectUserByUserName(login);
            if (user == null || !login.equals(user.getUserName()) || !"0".equals(user.getStatus()) || user.isAdmin()
                    || user.getRoles() == null || user.getRoles().size() != 1 || !role.equals(user.getRoles().get(0).getRoleId()))
                throw new ServiceException("请核对登录账号，仅允许匹配启用的学生账号");
            if (confirms.selectByUserId(user.getUserId()) != null) throw new ServiceException("本赛事已有该账号的报名或退赛记录");
        }
        entry.userId = user.getUserId();
        confirms.insert(entry);
        return create;
    }
}
