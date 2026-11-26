package com.labsafety.qa.document.controller;

import com.labsafety.qa.common.ApiResponse;
import com.labsafety.qa.common.PageResult;
import com.labsafety.qa.document.dto.DocDetailVO;
import com.labsafety.qa.document.dto.DocForm;
import com.labsafety.qa.document.dto.DocListItem;
import com.labsafety.qa.document.dto.SyncTaskVO;
import com.labsafety.qa.document.service.DocumentService;
import com.labsafety.qa.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doc")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<DocListItem>> page(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) Long categoryId,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(documentService.page(page, size, categoryId, status, keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<DocDetailVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(documentService.detailForAdmin(id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Long> create(@Valid @ModelAttribute DocForm form,
                                    @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(documentService.create(form, principal.getId()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @ModelAttribute DocForm form) {
        documentService.update(id, form);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/toggle")
    public ApiResponse<Void> toggle(@PathVariable Long id) {
        documentService.toggle(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/resync")
    public ApiResponse<Void> resync(@PathVariable Long id) {
        documentService.resync(id);
        return ApiResponse.ok();
    }

    @GetMapping("/{id}/sync-logs")
    public ApiResponse<List<SyncTaskVO>> syncLogs(@PathVariable Long id) {
        return ApiResponse.ok(documentService.syncLogs(id));
    }
}
