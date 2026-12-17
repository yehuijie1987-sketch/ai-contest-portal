package com.ruoyi.contest.service;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.contest.domain.PodcastMaterial;
import com.ruoyi.contest.mapper.PodcastFavoriteMapper;
import com.ruoyi.contest.mapper.PodcastMaterialMapper;

/** 播客材料 */
@Service
public class PodcastService {

    @Autowired
    private PodcastMaterialMapper mapper;
    @Autowired
    private PodcastFavoriteMapper favoriteMapper;

    public List<PodcastMaterial> publishedList() {
        PodcastMaterial q = new PodcastMaterial();
        q.publishStatus = "1";
        return mapper.selectList(q);
    }

    public List<PodcastMaterial> list(PodcastMaterial q) { return mapper.selectList(q); }

    public PodcastMaterial detail(Long id) {
        PodcastMaterial p = mapper.selectById(id);
        if (p == null) throw new ServiceException("播客不存在");
        return p;
    }

    public void play(Long id) {
        if (mapper.selectById(id) == null) throw new ServiceException("播客不存在");
        mapper.incrPlay(id);
    }

    public boolean toggleFavorite(Long userId, Long podcastId) {
        if (mapper.selectById(podcastId) == null) throw new ServiceException("播客不存在");
        if (favoriteMapper.exists(userId, podcastId) > 0) {
            favoriteMapper.delete(userId, podcastId);
            mapper.addFavoriteCount(podcastId, -1);
            return false;
        }
        favoriteMapper.insertIgnore(podcastId, userId);
        mapper.addFavoriteCount(podcastId, 1);
        return true;
    }

    public boolean isFavorited(Long userId, Long podcastId) {
        return favoriteMapper.exists(userId, podcastId) > 0;
    }

    public int add(PodcastMaterial p) {
        p.createBy = SecurityUtils.getUsername();
        if ("1".equals(p.publishStatus) && p.publishTime == null) p.publishTime = new Date();
        return mapper.insert(p);
    }

    public int edit(PodcastMaterial p) {
        p.updateBy = SecurityUtils.getUsername();
        if ("1".equals(p.publishStatus) && p.publishTime == null) p.publishTime = new Date();
        return mapper.update(p);
    }

    public int remove(Long id) { return mapper.deleteById(id); }
}