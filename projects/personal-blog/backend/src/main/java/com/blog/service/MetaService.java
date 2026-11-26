package com.blog.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.blog.common.BusinessException;
import com.blog.dto.MetaDtos;
import com.blog.entity.Article;
import com.blog.entity.Category;
import com.blog.entity.Tag;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类与标签业务。
 */
@Service
@RequiredArgsConstructor
public class MetaService {

    private final CategoryMapper categoryMapper;

    private final TagMapper tagMapper;

    private final ArticleMapper articleMapper;

    private final ArticleTagMapper articleTagMapper;

    public List<MetaDtos.CategoryVO> categories() {
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : categoryMapper.countPublishedByCategory()) {
            counts.put(((Number) row.get("categoryId")).longValue(),
                    ((Number) row.get("total")).longValue());
        }
        List<Category> list = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSort).orderByAsc(Category::getCategoryId));
        List<MetaDtos.CategoryVO> result = new ArrayList<>(list.size());
        for (Category category : list) {
            MetaDtos.CategoryVO vo = new MetaDtos.CategoryVO();
            vo.setCategoryId(category.getCategoryId());
            vo.setName(category.getName());
            vo.setDescription(category.getDescription());
            vo.setSort(category.getSort());
            vo.setArticleCount(counts.getOrDefault(category.getCategoryId(), 0L));
            result.add(vo);
        }
        return result;
    }

    public List<MetaDtos.TagVO> tags() {
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : tagMapper.countPublishedByTag()) {
            counts.put(((Number) row.get("tagId")).longValue(),
                    ((Number) row.get("total")).longValue());
        }
        List<Tag> list = tagMapper.selectList(Wrappers.<Tag>lambdaQuery().orderByAsc(Tag::getTagId));
        List<MetaDtos.TagVO> result = new ArrayList<>(list.size());
        for (Tag tag : list) {
            MetaDtos.TagVO vo = new MetaDtos.TagVO();
            vo.setTagId(tag.getTagId());
            vo.setName(tag.getName());
            vo.setArticleCount(counts.getOrDefault(tag.getTagId(), 0L));
            result.add(vo);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createCategory(Category category) {
        String name = requireName(category.getName());
        Long exists = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery().eq(Category::getName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "分类名称已存在");
        }
        Category entity = new Category();
        entity.setName(name);
        entity.setDescription(category.getDescription());
        entity.setSort(category.getSort() == null ? 0 : category.getSort());
        try {
            categoryMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "分类名称已存在");
        }
        return entity.getCategoryId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long id, Category category) {
        Category exists = categoryMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException(404, "分类不存在");
        }
        String name = requireName(category.getName());
        Long duplicate = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getName, name).ne(Category::getCategoryId, id));
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException(400, "分类名称已存在");
        }
        Category update = new Category();
        update.setCategoryId(id);
        update.setName(name);
        update.setDescription(category.getDescription());
        update.setSort(category.getSort() == null ? exists.getSort() : category.getSort());
        categoryMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        Long used = articleMapper.selectCount(Wrappers.<Article>lambdaQuery().eq(Article::getCategoryId, id));
        if (used != null && used > 0) {
            throw new BusinessException(400, "该分类下仍有 " + used + " 篇文章，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createTag(Tag tag) {
        String name = requireName(tag.getName());
        Long exists = tagMapper.selectCount(Wrappers.<Tag>lambdaQuery().eq(Tag::getName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "标签名称已存在");
        }
        Tag entity = new Tag();
        entity.setName(name);
        try {
            tagMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "标签名称已存在");
        }
        return entity.getTagId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateTag(Long id, Tag tag) {
        Tag exists = tagMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException(404, "标签不存在");
        }
        String name = requireName(tag.getName());
        Long duplicate = tagMapper.selectCount(Wrappers.<Tag>lambdaQuery()
                .eq(Tag::getName, name).ne(Tag::getTagId, id));
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException(400, "标签名称已存在");
        }
        Tag update = new Tag();
        update.setTagId(id);
        update.setName(name);
        tagMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteTag(Long id) {
        long used = articleTagMapper.countArticlesByTag(id);
        if (used > 0) {
            throw new BusinessException(400, "该标签已被 " + used + " 篇文章使用，无法删除");
        }
        tagMapper.deleteById(id);
    }

    private String requireName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessException(400, "名称不能为空");
        }
        String trimmed = name.trim();
        if (trimmed.length() > 50) {
            throw new BusinessException(400, "名称长度不能超过 50 个字符");
        }
        return trimmed;
    }
}
