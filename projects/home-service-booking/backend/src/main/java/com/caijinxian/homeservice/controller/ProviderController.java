package com.caijinxian.homeservice.controller;

import com.caijinxian.homeservice.common.ApiResponse;
import com.caijinxian.homeservice.mapper.ProviderMapper;
import com.caijinxian.homeservice.service.MatchingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 根据服务类别和服务区域推荐可接单的服务人员（公开接口）。
 */
@RestController
@RequestMapping("/providers")
public class ProviderController {

    private final ProviderMapper providerMapper;
    private final MatchingService matchingService;

    public ProviderController(ProviderMapper providerMapper, MatchingService matchingService) {
        this.providerMapper = providerMapper;
        this.matchingService = matchingService;
    }

    @GetMapping("/recommend")
    public ApiResponse<?> recommend(@RequestParam(required = false) String category,
                                    @RequestParam(required = false) String area) {
        String safeCategory = category == null ? "" : category;
        String safeArea = area == null ? "" : area;
        return ApiResponse.ok(matchingService.rank(providerMapper.selectList(null), safeCategory, safeArea));
    }
}
