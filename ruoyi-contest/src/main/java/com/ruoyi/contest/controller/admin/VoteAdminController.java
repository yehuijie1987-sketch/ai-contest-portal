package com.ruoyi.contest.controller.admin;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.contest.domain.Vote;
import com.ruoyi.contest.mapper.VoteMapper;
import com.ruoyi.contest.service.VoteService;

/** 投票管理 */
@RestController
@RequestMapping("/contest/vote")
public class VoteAdminController extends BaseController {

    @Autowired
    private VoteMapper voteMapper;
    @Autowired
    private VoteService voteService;

    @PreAuthorize("@ss.hasPermi('contest:vote:list')")
    @GetMapping("/list")
    public TableDataInfo list(Vote query) {
        startPage();
        return getDataTable(voteMapper.selectList(query));
    }

    @PreAuthorize("@ss.hasPermi('contest:vote:list')")
    @GetMapping("/stats")
    public AjaxResult stats(@RequestParam(defaultValue = "100") int topN) {
        Map<String, Object> data = new HashMap<>();
        data.put("ranking", voteService.ranking(Math.min(topN, 500)));
        return success(data);
    }

    /** 管理员强制撤回某用户投票 */
    @PreAuthorize("@ss.hasPermi('contest:vote:revoke')")
    @Log(title = "投票管理", businessType = BusinessType.UPDATE)
    @PostMapping("/revoke")
    public AjaxResult revoke(@RequestBody Vote body) {
        voteService.revoke(body.userId, body.projectId);
        return success();
    }

    /** 管理员删除投票记录（物理删除，Redis 计数同步回退） */
    @PreAuthorize("@ss.hasPermi('contest:vote:remove')")
    @Log(title = "投票管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{voteIds}")
    public AjaxResult remove(@PathVariable Long[] voteIds) {
        java.util.List<Vote> votes = voteMapper.selectByIds(voteIds);
        if (!votes.isEmpty()) voteService.adminDelete(votes);
        return success();
    }
}