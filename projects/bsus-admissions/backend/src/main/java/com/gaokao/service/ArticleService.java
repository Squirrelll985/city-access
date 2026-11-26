package com.gaokao.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.entity.Article;
import com.gaokao.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 资讯内容业务
 */
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleMapper articleMapper;

    public IPage<Article> page(long current, long size, String category, String province,
                               String keyword, Integer status) {
        var wrapper = Wrappers.<Article>lambdaQuery();
        if (StringUtils.hasText(category)) {
            wrapper.eq(Article::getCategory, category);
        }
        if (StringUtils.hasText(province)) {
            wrapper.and(w -> w.eq(Article::getProvince, province).or().isNull(Article::getProvince));
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Article::getTitle, keyword.trim());
        }
        if (status != null) {
            wrapper.eq(Article::getStatus, status);
        }
        wrapper.orderByDesc(Article::getPublishTime).orderByDesc(Article::getId);
        return articleMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public Article getById(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw BizException.notFound("资讯不存在或已删除");
        }
        return article;
    }

    /** 详情 + 浏览量自增 */
    public Article detail(Long id) {
        Article article = getById(id);
        articleMapper.update(null, Wrappers.<Article>lambdaUpdate()
                .eq(Article::getId, id)
                .setSql("view_count = view_count + 1"));
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        return article;
    }

    public Article create(Article article) {
        article.setId(null);
        if (article.getStatus() == null) {
            article.setStatus(1);
        }
        if (article.getViewCount() == null) {
            article.setViewCount(0);
        }
        if (article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        articleMapper.insert(article);
        return article;
    }

    public Article update(Long id, Article body) {
        getById(id);
        body.setId(id);
        articleMapper.updateById(body);
        return articleMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        articleMapper.deleteById(id);
    }

    public List<Article> latest(int limit, String category) {
        var wrapper = Wrappers.<Article>lambdaQuery()
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getPublishTime)
                .last("limit " + Math.min(Math.max(limit, 1), 50));
        if (StringUtils.hasText(category)) {
            wrapper.eq(Article::getCategory, category);
        }
        List<Article> list = articleMapper.selectList(wrapper);
        list.forEach(a -> a.setContent(null));
        return list;
    }
}
