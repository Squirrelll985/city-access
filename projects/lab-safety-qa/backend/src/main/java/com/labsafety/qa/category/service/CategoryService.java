package com.labsafety.qa.category.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.labsafety.qa.category.dto.CategoryNode;
import com.labsafety.qa.category.dto.CategorySaveRequest;
import com.labsafety.qa.category.entity.DocCategory;
import com.labsafety.qa.category.mapper.DocCategoryMapper;
import com.labsafety.qa.common.BizException;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CategoryService {

    private final DocCategoryMapper categoryMapper;
    private final DocDocumentMapper documentMapper;

    public CategoryService(DocCategoryMapper categoryMapper, DocDocumentMapper documentMapper) {
        this.categoryMapper = categoryMapper;
        this.documentMapper = documentMapper;
    }

    public List<CategoryNode> tree(String keyword) {
        List<DocCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<DocCategory>()
                .orderByAsc(DocCategory::getSortNo)
                .orderByAsc(DocCategory::getId));
        List<DocDocument> documents = documentMapper.selectList(new LambdaQueryWrapper<DocDocument>()
                .ne(DocDocument::getStatus, "DELETED"));
        Map<Long, Long> directCounts = new HashMap<>();
        for (DocDocument document : documents) {
            directCounts.merge(document.getCategoryId(), 1L, Long::sum);
        }
        Map<Long, CategoryNode> nodeMap = new LinkedHashMap<>();
        for (DocCategory category : categories) {
            CategoryNode node = new CategoryNode();
            node.setId(category.getId());
            node.setParentId(category.getParentId());
            node.setName(category.getName());
            node.setCode(category.getCode());
            node.setIcon(category.getIcon());
            node.setCoverUrl(category.getCoverUrl());
            node.setSortNo(category.getSortNo());
            node.setEnabled(category.getEnabled());
            node.setDocCount(directCounts.getOrDefault(category.getId(), 0L));
            nodeMap.put(category.getId(), node);
        }
        List<CategoryNode> roots = new ArrayList<>();
        for (CategoryNode node : nodeMap.values()) {
            Long parentId = node.getParentId() == null ? 0L : node.getParentId();
            CategoryNode parent = nodeMap.get(parentId);
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        roots.sort(Comparator.comparing(CategoryNode::getSortNo, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(CategoryNode::getId));
        for (CategoryNode root : roots) {
            aggregate(root);
        }
        if (keyword != null && !keyword.isBlank()) {
            String term = keyword.trim();
            return prune(roots, term);
        }
        return roots;
    }

    private long aggregate(CategoryNode node) {
        long total = node.getDocCount();
        for (CategoryNode child : node.getChildren()) {
            total += aggregate(child);
        }
        node.setDocCount(total);
        return total;
    }

    private List<CategoryNode> prune(List<CategoryNode> nodes, String keyword) {
        List<CategoryNode> result = new ArrayList<>();
        for (CategoryNode node : nodes) {
            List<CategoryNode> children = prune(node.getChildren(), keyword);
            if (node.getName().contains(keyword) || !children.isEmpty()) {
                CategoryNode copy = new CategoryNode();
                copy.setId(node.getId());
                copy.setParentId(node.getParentId());
                copy.setName(node.getName());
                copy.setCode(node.getCode());
                copy.setIcon(node.getIcon());
                copy.setCoverUrl(node.getCoverUrl());
                copy.setSortNo(node.getSortNo());
                copy.setEnabled(node.getEnabled());
                copy.setDocCount(node.getDocCount());
                copy.setChildren(children);
                result.add(copy);
            }
        }
        return result;
    }

    public List<DocCategory> allEnabled() {
        return categoryMapper.selectList(new LambdaQueryWrapper<DocCategory>()
                .eq(DocCategory::getEnabled, 1)
                .orderByAsc(DocCategory::getSortNo)
                .orderByAsc(DocCategory::getId));
    }

    public DocCategory require(Long id) {
        DocCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw BizException.notFound("分类不存在");
        }
        return category;
    }

    public Map<Long, DocCategory> categoryMap() {
        Map<Long, DocCategory> map = new HashMap<>();
        for (DocCategory category : categoryMapper.selectList(null)) {
            map.put(category.getId(), category);
        }
        return map;
    }

    @Transactional
    public Long create(CategorySaveRequest request) {
        Long parentId = request.getParentId() == null ? 0L : request.getParentId();
        validateParent(parentId, null);
        checkDuplicate(parentId, request.getName(), null);
        DocCategory category = new DocCategory();
        category.setParentId(parentId);
        category.setName(request.getName().trim());
        category.setCode("c" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        category.setIcon(request.getIcon() == null || request.getIcon().isBlank() ? "folder" : request.getIcon());
        category.setCoverUrl(request.getCoverUrl() == null || request.getCoverUrl().isBlank()
                ? "/covers/default.svg" : request.getCoverUrl());
        category.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        category.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        category.setCreatedAt(LocalDateTime.now());
        category.setUpdatedAt(LocalDateTime.now());
        categoryMapper.insert(category);
        return category.getId();
    }

    @Transactional
    public void update(Long id, CategorySaveRequest request) {
        DocCategory category = require(id);
        Long parentId = request.getParentId() == null ? 0L : request.getParentId();
        validateParent(parentId, id);
        checkDuplicate(parentId, request.getName(), id);
        category.setParentId(parentId);
        category.setName(request.getName().trim());
        category.setIcon(request.getIcon());
        category.setCoverUrl(request.getCoverUrl());
        category.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        category.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        category.setUpdatedAt(LocalDateTime.now());
        categoryMapper.updateById(category);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        long children = categoryMapper.selectCount(new LambdaQueryWrapper<DocCategory>()
                .eq(DocCategory::getParentId, id));
        if (children > 0) {
            throw BizException.badRequest("该分类下还有" + children + "个子分类，请先处理子分类");
        }
        long docs = documentMapper.selectCount(new LambdaQueryWrapper<DocDocument>()
                .eq(DocDocument::getCategoryId, id)
                .ne(DocDocument::getStatus, "DELETED"));
        if (docs > 0) {
            throw BizException.badRequest("该分类下还有" + docs + "篇文档，请先移动或删除");
        }
        categoryMapper.deleteById(id);
    }

    private void validateParent(Long parentId, Long selfId) {
        if (parentId == null || parentId == 0) {
            return;
        }
        if (parentId.equals(selfId)) {
            throw BizException.badRequest("上级分类不能选择自身");
        }
        DocCategory parent = require(parentId);
        if (parent.getParentId() != null && parent.getParentId() > 0) {
            throw BizException.badRequest("系统最多支持两级分类");
        }
        if (selfId != null) {
            long descendants = categoryMapper.selectCount(new LambdaQueryWrapper<DocCategory>()
                    .eq(DocCategory::getParentId, selfId));
            if (descendants > 0 && parentId.equals(selfId)) {
                throw BizException.badRequest("不能将分类移动到其子分类下");
            }
        }
    }

    private void checkDuplicate(Long parentId, String name, Long excludeId) {
        LambdaQueryWrapper<DocCategory> wrapper = new LambdaQueryWrapper<DocCategory>()
                .eq(DocCategory::getParentId, parentId)
                .eq(DocCategory::getName, name.trim());
        if (excludeId != null) {
            wrapper.ne(DocCategory::getId, excludeId);
        }
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw BizException.conflict("同一层级下已存在同名分类");
        }
    }
}
