package com.labsafety.qa.document.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.labsafety.qa.category.entity.DocCategory;
import com.labsafety.qa.category.mapper.DocCategoryMapper;
import com.labsafety.qa.category.service.CategoryService;
import com.labsafety.qa.common.BizException;
import com.labsafety.qa.common.PageResult;
import com.labsafety.qa.document.dto.DocDetailVO;
import com.labsafety.qa.document.dto.DocForm;
import com.labsafety.qa.document.dto.DocListItem;
import com.labsafety.qa.document.dto.SyncTaskVO;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import com.labsafety.qa.rag.entity.RagEmbeddingTask;
import com.labsafety.qa.rag.mapper.RagChunkMapper;
import com.labsafety.qa.rag.mapper.RagEmbeddingTaskMapper;
import com.labsafety.qa.rag.service.RagIndexService;
import com.labsafety.qa.rag.service.RagSyncScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DocumentService {

    private final DocDocumentMapper documentMapper;
    private final DocCategoryMapper categoryMapper;
    private final CategoryService categoryService;
    private final RagChunkMapper chunkMapper;
    private final RagEmbeddingTaskMapper taskMapper;
    private final RagIndexService ragIndexService;
    private final RagSyncScheduler ragSyncScheduler;
    private final FileTextExtractor fileTextExtractor;

    public DocumentService(DocDocumentMapper documentMapper, DocCategoryMapper categoryMapper,
                           CategoryService categoryService, RagChunkMapper chunkMapper,
                           RagEmbeddingTaskMapper taskMapper, RagIndexService ragIndexService,
                           RagSyncScheduler ragSyncScheduler, FileTextExtractor fileTextExtractor) {
        this.documentMapper = documentMapper;
        this.categoryMapper = categoryMapper;
        this.categoryService = categoryService;
        this.chunkMapper = chunkMapper;
        this.taskMapper = taskMapper;
        this.ragIndexService = ragIndexService;
        this.ragSyncScheduler = ragSyncScheduler;
        this.fileTextExtractor = fileTextExtractor;
    }

    public PageResult<DocListItem> page(long page, long size, Long categoryId, String status, String keyword) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LambdaQueryWrapper<DocDocument> wrapper = new LambdaQueryWrapper<DocDocument>()
                .ne(DocDocument::getStatus, "DELETED");
        if (categoryId != null && categoryId > 0) {
            wrapper.eq(DocDocument::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(DocDocument::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(DocDocument::getTitle, keyword.trim());
        }
        wrapper.orderByDesc(DocDocument::getUpdatedAt);
        Page<DocDocument> result = documentMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        Map<Long, DocCategory> categories = categoryService.categoryMap();
        List<DocListItem> items = new ArrayList<>();
        for (DocDocument document : result.getRecords()) {
            items.add(toListItem(document, categories, true));
        }
        return PageResult.of(items, result.getTotal(), safePage, safeSize);
    }

    public DocDetailVO detailForAdmin(Long id) {
        DocDocument document = requireDocument(id, true);
        return toDetail(document);
    }

    public DocDetailVO detailForPortal(Long id) {
        DocDocument document = requireDocument(id, false);
        if (!"ONLINE".equals(document.getStatus())) {
            throw BizException.notFound("文档已下架");
        }
        documentMapper.incrementView(id);
        document.setViewCount(document.getViewCount() == null ? 1 : document.getViewCount() + 1);
        return toDetail(document);
    }

    @Transactional
    public Long create(DocForm form, Long adminId) {
        DocCategory category = categoryService.require(form.getCategoryId());
        String content = resolveContent(form);
        DocDocument document = new DocDocument();
        document.setCategoryId(category.getId());
        document.setTitle(form.getTitle().trim());
        document.setSummary(resolveSummary(form.getSummary(), content));
        document.setContentText(content);
        document.setCoverUrl(category.getCoverUrl() == null || category.getCoverUrl().isBlank()
                ? "/covers/default.svg" : category.getCoverUrl());
        document.setStatus("PENDING");
        document.setViewCount(0);
        document.setCreatedBy(adminId);
        document.setCreatedAt(LocalDateTime.now());
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.insert(document);
        ragSyncScheduler.scheduleSync(document.getId(), true);
        return document.getId();
    }

    @Transactional
    public void update(Long id, DocForm form) {
        DocDocument document = requireDocument(id, true);
        DocCategory category = categoryService.require(form.getCategoryId());
        String previousStatus = document.getStatus();
        String newContent = resolveOptionalContent(form);
        boolean contentChanged = newContent != null && !newContent.trim().equals(document.getContentText());
        document.setCategoryId(category.getId());
        document.setTitle(form.getTitle().trim());
        document.setSummary(resolveSummary(form.getSummary(), newContent == null ? document.getContentText() : newContent));
        if (contentChanged) {
            document.setContentText(newContent.trim());
            document.setStatus("PENDING");
        }
        document.setCoverUrl(category.getCoverUrl() == null || category.getCoverUrl().isBlank()
                ? "/covers/default.svg" : category.getCoverUrl());
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.updateById(document);
        if (contentChanged) {
            ragSyncScheduler.scheduleSync(document.getId(), !"OFFLINE".equals(previousStatus));
        }
    }

    @Transactional
    public void delete(Long id) {
        DocDocument document = requireDocument(id, true);
        ragIndexService.removeDocumentIndex(id);
        document.setStatus("DELETED");
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.updateById(document);
    }

    @Transactional
    public void toggle(Long id) {
        DocDocument document = requireDocument(id, true);
        if ("ONLINE".equals(document.getStatus())) {
            document.setStatus("OFFLINE");
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(document);
            return;
        }
        long chunks = chunkMapper.selectCount(new LambdaQueryWrapper<com.labsafety.qa.rag.entity.RagChunk>()
                .eq(com.labsafety.qa.rag.entity.RagChunk::getDocId, id));
        if (chunks > 0 && !"FAILED".equals(document.getStatus())) {
            document.setStatus("ONLINE");
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(document);
        } else {
            document.setStatus("PENDING");
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(document);
            ragSyncScheduler.scheduleSync(id, true);
        }
    }

    @Transactional
    public void resync(Long id) {
        DocDocument document = requireDocument(id, true);
        boolean publish = !"OFFLINE".equals(document.getStatus());
        document.setStatus("PENDING");
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.updateById(document);
        ragSyncScheduler.scheduleSync(id, publish);
    }

    public List<SyncTaskVO> syncLogs(Long id) {
        requireDocument(id, true);
        List<RagEmbeddingTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<RagEmbeddingTask>()
                .eq(RagEmbeddingTask::getDocId, id)
                .orderByDesc(RagEmbeddingTask::getId)
                .last("LIMIT 20"));
        return tasks.stream().map(task -> new SyncTaskVO(task.getId(), task.getDocId(), task.getStatus(),
                task.getChunkCount(), task.getErrorMessage(), task.getDurationMs(),
                task.getCreatedAt(), task.getFinishedAt())).toList();
    }

    private String resolveContent(DocForm form) {
        String content = resolveOptionalContent(form);
        if (!StringUtils.hasText(content)) {
            throw BizException.badRequest("请粘贴正文或上传 .md、.txt、.docx 文件");
        }
        return content.trim();
    }

    private String resolveOptionalContent(DocForm form) {
        MultipartFile file = form.getFile();
        if (file != null && !file.isEmpty()) {
            return fileTextExtractor.extract(file);
        }
        if (StringUtils.hasText(form.getContent())) {
            return form.getContent();
        }
        return null;
    }

    private String resolveSummary(String summary, String content) {
        if (StringUtils.hasText(summary)) {
            return summary.trim();
        }
        String plain = content.replaceAll("\\s+", " ").trim();
        return plain.length() <= 120 ? plain : plain.substring(0, 120) + "...";
    }

    private DocDocument requireDocument(Long id, boolean includeDeleted) {
        DocDocument document = documentMapper.selectById(id);
        if (document == null || (!includeDeleted && "DELETED".equals(document.getStatus()))) {
            throw BizException.notFound("文档不存在");
        }
        return document;
    }

    private DocListItem toListItem(DocDocument document, Map<Long, DocCategory> categories, boolean withSync) {
        DocListItem item = new DocListItem();
        item.setId(document.getId());
        item.setCategoryId(document.getCategoryId());
        DocCategory category = categories.get(document.getCategoryId());
        item.setCategoryName(category == null ? "未分类" : category.getName());
        item.setTitle(document.getTitle());
        item.setSummary(document.getSummary());
        item.setCoverUrl(document.getCoverUrl());
        item.setStatus(document.getStatus());
        item.setViewCount(document.getViewCount());
        item.setCreatedAt(document.getCreatedAt());
        item.setUpdatedAt(document.getUpdatedAt());
        item.setChunkCount(chunkMapper.selectCount(new LambdaQueryWrapper<com.labsafety.qa.rag.entity.RagChunk>()
                .eq(com.labsafety.qa.rag.entity.RagChunk::getDocId, document.getId())));
        if (withSync) {
            RagEmbeddingTask task = taskMapper.selectOne(new LambdaQueryWrapper<RagEmbeddingTask>()
                    .eq(RagEmbeddingTask::getDocId, document.getId())
                    .orderByDesc(RagEmbeddingTask::getId)
                    .last("LIMIT 1"));
            if (task != null) {
                item.setSyncStatus(task.getStatus());
                item.setSyncError(task.getErrorMessage());
                item.setLastSyncAt(task.getFinishedAt() == null ? task.getCreatedAt() : task.getFinishedAt());
            } else {
                item.setSyncStatus("NONE");
            }
        }
        return item;
    }

    private DocDetailVO toDetail(DocDocument document) {
        DocDetailVO detail = new DocDetailVO();
        detail.setId(document.getId());
        detail.setCategoryId(document.getCategoryId());
        DocCategory category = categoryMapper.selectById(document.getCategoryId());
        detail.setCategoryName(category == null ? "未分类" : category.getName());
        detail.setTitle(document.getTitle());
        detail.setSummary(document.getSummary());
        detail.setContent(document.getContentText());
        detail.setCoverUrl(document.getCoverUrl());
        detail.setStatus(document.getStatus());
        detail.setViewCount(document.getViewCount());
        detail.setCreatedAt(document.getCreatedAt());
        detail.setUpdatedAt(document.getUpdatedAt());
        return detail;
    }
}
