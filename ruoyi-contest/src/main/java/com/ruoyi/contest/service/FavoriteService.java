package com.ruoyi.contest.service;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.contest.domain.Favorite;
import com.ruoyi.contest.domain.Project;
import com.ruoyi.contest.mapper.FavoriteMapper;
import com.ruoyi.contest.mapper.ProjectMapper;

/** 作品收藏 */
@Service
public class FavoriteService {

    @Autowired
    private FavoriteMapper favoriteMapper;
    @Autowired
    private ProjectMapper projectMapper;

    /** 切换收藏，返回收藏后状态 */
    public boolean toggle(Long userId, Long projectId) {
        Project p = projectMapper.selectById(projectId);
        if (p == null) throw new ServiceException("作品不存在");
        if (favoriteMapper.exists(userId, projectId) > 0) {
            favoriteMapper.delete(userId, projectId);
            projectMapper.addFavoriteCount(projectId, -1);
            return false;
        }
        Favorite f = new Favorite();
        f.userId = userId;
        f.projectId = projectId;
        favoriteMapper.insertIgnore(f);
        projectMapper.addFavoriteCount(projectId, 1);
        return true;
    }

    public List<Favorite> mine(Long userId) {
        return favoriteMapper.selectMine(userId);
    }
}