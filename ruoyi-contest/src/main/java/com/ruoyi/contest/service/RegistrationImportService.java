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
    @Autowired private TeamService teams;
    public static final String[] TEAM_COLUMNS = {"团队名称","姓名","工号","是否组长","登录账号"};
    public static final String[] COLUMNS = {"登录账号", "真实姓名", "学号/工号", "学院", "手机号"};
    @Autowired private RegistrationMapper registration;
    @Autowired private ContestConfirmMapper confirms;
    @Autowired private ISysUserService users;
    @Autowired private ISysConfigService config;
    @Autowired private TransactionTemplate transaction;

    @org.springframework.transaction.annotation.Transactional
    public void supplement(Long id,ContestConfirm input) {
        checkMode();
        ContestConfirm leader=confirms.selectByUserId(teams.lock(id));
        if (leader==null || !"0".equals(leader.confirmStatus)) throw new ServiceException("队伍已退赛");
        teams.requireMutable(id);
        teams.checkSeat(id);
        teams.bump(id);
        Long role=registration.studentRole();
        if (role==null) throw new ServiceException("请先启用参赛队伍角色");
        String login=input.userName==null ? "" : input.userName.strip();
        add(new String[]{login,input.realName,input.studentNo,"",""},role,config.selectConfigByKey("sys.user.initPassword"),leader,null,false);
    }

    private void checkMode() {
        String mode = registration.mode(getSchoolId(), getContestId());
        if (!"import".equals(mode) && !"both".equals(mode)) throw new ServiceException("本场赛事未开放名单导入");
    }

    public Map<String,Object> read(MultipartFile file) {
        Map<String,Object> result=read(file,false);
        registration.logImport(getSchoolId(),getContestId(),SecurityUtils.getUsername(),(int)result.get("imported"),
            (int)result.get("created"),((List<?>)result.get("errors")).size());
        return result;
    }

    public Map<String,Object> read(MultipartFile file, boolean preview) {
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
            if (header!=null && "团队名称".equals(fmt.formatCellValue(header.getCell(0)).strip()))
                return importTeams(sheet,fmt,role,password,preview);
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
                    boolean added = transaction.execute(status -> add(values, role, password, null, values[1]+"队-"+values[2],preview));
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

    private record Member(int line,String[] cells,boolean invalid) {}

    private Map<String,Object> importTeams(Sheet sheet,DataFormatter fmt,Long role,String password,boolean preview) {
        for (int i=0;i<5;i++) {
            String title=fmt.formatCellValue(sheet.getRow(0).getCell(i)).strip();
            if (i==4 && title.isEmpty() || i==2 && Set.of("学号","学号/工号").contains(title)) continue;
            if (!TEAM_COLUMNS[i].equals(title)) throw new ServiceException("请保留团队模板列名及顺序");
        }
        Map<String,List<Member>> groups=new LinkedHashMap<>();
        String title="";
        for (Row row:sheet) {
            if (row.getRowNum()==0) continue;
            String[] v=new String[5];
            boolean invalid=false;
            for (int i=0;i<5;i++) {
                Cell cell=row.getCell(i);
                if (cell!=null && (cell.getCellType()==CellType.FORMULA || cell.getCellType()==CellType.ERROR)) invalid=true;
                v[i]=fmt.formatCellValue(cell).strip();
            }
            if (Arrays.stream(v).allMatch(String::isEmpty)) continue;
            if (!v[0].isEmpty()) title=v[0];
            groups.computeIfAbsent(title,k->new ArrayList<>()).add(new Member(row.getRowNum()+1,v,invalid));
        }
        if (groups.isEmpty()) throw new ServiceException("模板中没有团队数据");
        var limits=teams.rules();
        int imported=0,created=0;
        List<Map<String,Object>> errors=new ArrayList<>();
        Set<String> numbers=new HashSet<>(), accounts=new HashSet<>();
        for (var group:groups.entrySet()) {
            List<Member> rows=group.getValue();
            int first=rows.get(0).line;
            try {
                if (group.getKey().isBlank()) throw new ServiceException("首行缺少团队名称");
                if (group.getKey().length()>80 || registration.existingTeam(getSchoolId(),getContestId(),group.getKey())>0)
                    throw new ServiceException("队名重复或超过80字");
                if (rows.size()<limits.min() || rows.size()>limits.max()) throw new ServiceException("团队人数超出赛事范围");
                Set<String> localNumbers=new HashSet<>(), localAccounts=new HashSet<>();
                for (Member m:rows) {
                    if (m.invalid || !Set.of("是","否").contains(m.cells[3])) throw new ServiceException("第"+m.line+"行含公式、错误值或组长标记无效");
                    if (numbers.contains(m.cells[2]) || !localNumbers.add(m.cells[2]) ||
                        (!m.cells[4].isBlank() && (accounts.contains(m.cells[4]) || !localAccounts.add(m.cells[4]))))
                        throw new ServiceException("第"+m.line+"行与前面的成员重复");
                }
                if (rows.stream().filter(m->"是".equals(m.cells[3])).count()!=1) throw new ServiceException("每队须有且仅有一名组长");
                rows.sort(Comparator.comparing(m -> !"是".equals(m.cells[3])));
                created+=transaction.execute(status -> {
                    int added=0;
                    ContestConfirm leader=new ContestConfirm();
                    for (Member m:rows) {
                        String[] v=m.cells;
                        try {
                            if (add(new String[]{v[4],v[1],v[2],"",""},role,password,leader,group.getKey(),preview)) added++;
                        } catch (ServiceException e) { throw new ServiceException("第"+m.line+"行："+e.getMessage()); }
                    }
                    return added;
                });
                numbers.addAll(localNumbers);
                accounts.addAll(localAccounts);
                imported+=rows.size();
            } catch (ServiceException | DuplicateKeyException e) {
                errors.add(Map.of("row",first,"reason",group.getKey()+" · "+(e instanceof ServiceException ? e.getMessage() : "账号或学号重复")));
            }
        }
        return Map.of("teams",groups.size()-errors.size(),"imported",imported,"created",created,"errors",errors);
    }

    private boolean add(String[] values, Long role, String password, ContestConfirm leader, String title, boolean preview) {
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
            if (preview) return true;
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
        if (preview) return false;
        entry.userId = user.getUserId();
        entry.teamId = leader==null || leader.teamId==null ? teams.create(title,entry.userId) : leader.teamId;
        if (leader!=null) leader.teamId=entry.teamId;
        confirms.insert(entry);
        return create;
    }
}
