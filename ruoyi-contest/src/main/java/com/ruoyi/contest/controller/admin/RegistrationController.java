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
    @Autowired private RegistrationImportService importer;
    @Autowired private ContestService contest;

    @PreAuthorize("@ss.hasPermi('contest:registration:list')")
    @GetMapping("/summary")
    public AjaxResult summary() {
        Map<String,Object> info = contest.registrationInfo();
        info.put("events", mapper.events(getUserId(), getLoginUser().getUser().isAdmin()));
        info.put("schoolCode",getSchoolCode());
        info.put("contestCode",getContestCode());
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
            List<String> columns = new ArrayList<>(List.of(RegistrationImportService.COLUMNS));
            if (roster != null) columns.addAll(List.of("报名来源","报名状态","报名时间"));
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
                    String[] values = {c.userName,c.realName,c.studentNo,c.college,c.phone,
                        "import".equals(c.source) ? "名单导入" : "自主报名", "0".equals(c.confirmStatus) ? "已报名" : "已退赛",
                        c.confirmTime == null ? "" : fmt.format(c.confirmTime)};
                    for (int i=0; i<values.length; i++) row.createCell(i).setCellValue(values[i]);
                }
            }
            book.write(response.getOutputStream());
        }
    }
}
