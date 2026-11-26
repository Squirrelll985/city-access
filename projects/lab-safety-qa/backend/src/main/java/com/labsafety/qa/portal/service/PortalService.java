package com.labsafety.qa.portal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.labsafety.qa.category.entity.DocCategory;
import com.labsafety.qa.category.service.CategoryService;
import com.labsafety.qa.chat.entity.ChatMessage;
import com.labsafety.qa.chat.mapper.ChatMessageMapper;
import com.labsafety.qa.common.BizException;
import com.labsafety.qa.common.PageResult;
import com.labsafety.qa.document.dto.DocDetailVO;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import com.labsafety.qa.document.service.DocumentService;
import com.labsafety.qa.portal.dto.PortalDocCard;
import com.labsafety.qa.portal.dto.PortalHome;
import com.labsafety.qa.portal.dto.PortalHomeCategory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PortalService {

    private final CategoryService categoryService;
    private final DocDocumentMapper documentMapper;
    private final ChatMessageMapper messageMapper;
    private final DocumentService documentService;

    public PortalService(CategoryService categoryService, DocDocumentMapper documentMapper,
                         ChatMessageMapper messageMapper, DocumentService documentService) {
        this.categoryService = categoryService;
        this.documentMapper = documentMapper;
        this.messageMapper = messageMapper;
        this.documentService = documentService;
    }

    public PortalHome home() {
        List<DocCategory> all = categoryService.allEnabled();
        Map<Long, DocCategory> categoryMap = new LinkedHashMap<>();
        for (DocCategory category : all) {
            categoryMap.put(category.getId(), category);
        }
        Map<Long, List<Long>> children = new HashMap<>();
        List<DocCategory> roots = new ArrayList<>();
        for (DocCategory category : all) {
            if (category.getParentId() == null || category.getParentId() == 0) {
                roots.add(category);
            } else {
                children.computeIfAbsent(category.getParentId(), key -> new ArrayList<>()).add(category.getId());
            }
        }
        List<PortalHomeCategory> result = new ArrayList<>();
        for (DocCategory root : roots) {
            List<Long> ids = new ArrayList<>();
            ids.add(root.getId());
            ids.addAll(children.getOrDefault(root.getId(), List.of()));
            List<DocDocument> documents = documentMapper.selectList(new LambdaQueryWrapper<DocDocument>()
                    .in(DocDocument::getCategoryId, ids)
                    .eq(DocDocument::getStatus, "ONLINE")
                    .orderByDesc(DocDocument::getUpdatedAt)
                    .last("LIMIT 6"));
            long count = documentMapper.selectCount(new LambdaQueryWrapper<DocDocument>()
                    .in(DocDocument::getCategoryId, ids)
                    .eq(DocDocument::getStatus, "ONLINE"));
            List<PortalDocCard> cards = documents.stream()
                    .map(document -> toCard(document, categoryMap))
                    .toList();
            result.add(new PortalHomeCategory(root.getId(), root.getName(), root.getCode(), root.getIcon(),
                    root.getCoverUrl(), count, cards));
        }
        long documentCount = documentMapper.selectCount(new LambdaQueryWrapper<DocDocument>()
                .eq(DocDocument::getStatus, "ONLINE"));
        long questionCount = messageMapper.selectCount(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getRoleCode, "ASSISTANT"));
        return new PortalHome(result, documentCount, questionCount);
    }

    public PageResult<PortalDocCard> categoryDocuments(Long categoryId, long page, long size) {
        DocCategory category = categoryService.require(categoryId);
        List<Long> ids = new ArrayList<>();
        ids.add(category.getId());
        List<DocCategory> children = categoryService.allEnabled().stream()
                .filter(item -> category.getId().equals(item.getParentId()))
                .toList();
        for (DocCategory child : children) {
            ids.add(child.getId());
        }
        long safePage = Math.max(1, page);
        long safeSize = Math.min(50, Math.max(1, size));
        Page<DocDocument> result = documentMapper.selectPage(new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<DocDocument>()
                        .in(DocDocument::getCategoryId, ids)
                        .eq(DocDocument::getStatus, "ONLINE")
                        .orderByDesc(DocDocument::getUpdatedAt));
        Map<Long, DocCategory> categoryMap = categoryService.categoryMap();
        List<PortalDocCard> cards = result.getRecords().stream()
                .map(document -> toCard(document, categoryMap))
                .toList();
        return PageResult.of(cards, result.getTotal(), safePage, safeSize);
    }

    public PageResult<PortalDocCard> search(String keyword, long page, long size) {
        if (!StringUtils.hasText(keyword)) {
            throw BizException.badRequest("请输入搜索关键词");
        }
        long safePage = Math.max(1, page);
        long safeSize = Math.min(50, Math.max(1, size));
        String term = keyword.trim();
        Page<DocDocument> result = documentMapper.selectPage(new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<DocDocument>()
                        .eq(DocDocument::getStatus, "ONLINE")
                        .and(wrapper -> wrapper.like(DocDocument::getTitle, term)
                                .or().like(DocDocument::getSummary, term))
                        .orderByDesc(DocDocument::getUpdatedAt));
        Map<Long, DocCategory> categoryMap = categoryService.categoryMap();
        List<PortalDocCard> cards = result.getRecords().stream()
                .map(document -> toCard(document, categoryMap))
                .toList();
        return PageResult.of(cards, result.getTotal(), safePage, safeSize);
    }

    public DocDetailVO documentDetail(Long id) {
        return documentService.detailForPortal(id);
    }

    private PortalDocCard toCard(DocDocument document, Map<Long, DocCategory> categoryMap) {
        DocCategory category = categoryMap.get(document.getCategoryId());
        String cover = document.getCoverUrl();
        if (cover == null || cover.isBlank()) {
            cover = category == null ? "/covers/default.svg" : category.getCoverUrl();
        }
        return new PortalDocCard(document.getId(), document.getTitle(), document.getSummary(), cover,
                document.getCategoryId(), category == null ? "未分类" : category.getName(), document.getUpdatedAt());
    }
}
