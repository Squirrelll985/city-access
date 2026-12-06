package com.material.platform.controller;

import com.material.platform.common.Result;
import com.material.platform.entity.SysRole;
import com.material.platform.service.RoleQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RoleController {

    private final RoleQueryService roleQueryService;

    @GetMapping
    public Result<List<SysRole>> list() {
        return Result.ok(roleQueryService.listAll());
    }
}
