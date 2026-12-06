package com.material.platform.controller;

import com.material.platform.common.Result;
import com.material.platform.entity.ExpDataFieldTemplate;
import com.material.platform.entity.ExpExperimentType;
import com.material.platform.service.ExperimentTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/experiment-types")
@RequiredArgsConstructor
public class ExperimentTypePublicController {

    private final ExperimentTypeService experimentTypeService;

    @GetMapping("/enabled")
    public Result<List<ExpExperimentType>> enabled() {
        return Result.ok(experimentTypeService.listEnabled());
    }

    @GetMapping("/{id}/templates")
    @PreAuthorize("hasAnyRole('EXPERIMENTER','AUDITOR','ADMIN')")
    public Result<List<ExpDataFieldTemplate>> templates(@PathVariable Long id) {
        return Result.ok(experimentTypeService.listTemplates(id));
    }
}
