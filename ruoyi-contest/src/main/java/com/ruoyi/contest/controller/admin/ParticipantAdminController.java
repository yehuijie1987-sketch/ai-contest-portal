package com.ruoyi.contest.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.contest.mapper.ContestConfirmMapper;

/** 学校/赛事管理员清理错误参赛确认 */
@RestController
@RequestMapping("/contest/participant")
public class ParticipantAdminController extends BaseController {
    @Autowired private ContestConfirmMapper confirmMapper;

    @DeleteMapping("/{userId}")
    public AjaxResult delete(@PathVariable Long userId) {
        confirmMapper.deleteByUser(userId);
        return success();
    }
}
