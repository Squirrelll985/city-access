package com.labsafety.qa.portal.controller;

import com.labsafety.qa.common.ApiResponse;
import com.labsafety.qa.common.PageResult;
import com.labsafety.qa.document.dto.DocDetailVO;
import com.labsafety.qa.portal.dto.PortalDocCard;
import com.labsafety.qa.portal.dto.PortalHome;
import com.labsafety.qa.portal.service.PortalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final PortalService portalService;

    public PortalController(PortalService portalService) {
        this.portalService = portalService;
    }

    @GetMapping("/home")
    public ApiResponse<PortalHome> home() {
        return ApiResponse.ok(portalService.home());
    }

    @GetMapping("/categories/{id}/documents")
    public ApiResponse<PageResult<PortalDocCard>> categoryDocuments(@PathVariable Long id,
                                                                    @RequestParam(defaultValue = "1") long page,
                                                                    @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(portalService.categoryDocuments(id, page, size));
    }

    @GetMapping("/search")
    public ApiResponse<PageResult<PortalDocCard>> search(@RequestParam String keyword,
                                                         @RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(portalService.search(keyword, page, size));
    }

    @GetMapping("/documents/{id}")
    public ApiResponse<DocDetailVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(portalService.documentDetail(id));
    }
}
