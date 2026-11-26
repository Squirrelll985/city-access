package com.gaokao.controller;

import com.gaokao.common.BizException;
import com.gaokao.common.R;
import com.gaokao.dto.GenerateRequest;
import com.gaokao.entity.RiskAssessment;
import com.gaokao.entity.VolunteerItem;
import com.gaokao.entity.VolunteerPlan;
import com.gaokao.security.UserContext;
import com.gaokao.service.VolunteerGenerateService;
import com.gaokao.service.VolunteerPlanService;
import com.gaokao.service.WordExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个性化志愿填报：生成 / 保存 / 排序 / 风险评估 / 导出 Word
 */
@RestController
@RequestMapping("/api/volunteer")
@RequiredArgsConstructor
public class VolunteerController {

    private final VolunteerGenerateService generateService;
    private final VolunteerPlanService planService;
    private final WordExportService wordExportService;

    /** 一键生成推荐志愿（最多 96 条，游客可预览） */
    @com.gaokao.security.PublicApi
    @PostMapping("/generate")
    public R<Map<String, Object>> generate(@RequestBody GenerateRequest req) {
        return R.ok(generateService.generate(req));
    }

    @GetMapping("/plans")
    public R<List<VolunteerPlan>> plans() {
        return R.ok(planService.list(UserContext.userId()));
    }

    @PostMapping("/plans")
    public R<VolunteerPlan> savePlan(@RequestBody VolunteerPlan plan) {
        return R.ok("保存成功", planService.save(UserContext.userId(), plan));
    }

    @PostMapping("/plans/{id}/items")
    public R<Void> saveItems(@PathVariable Long id, @RequestBody List<VolunteerItem> items) {
        planService.saveItems(UserContext.userId(), id, items);
        return R.ok("志愿已保存", null);
    }

    @GetMapping("/plans/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(planService.detail(UserContext.userId(), id));
    }

    @PutMapping("/plans/{id}/reorder")
    public R<Void> reorder(@PathVariable Long id, @RequestBody List<Long> itemIds) {
        planService.reorder(UserContext.userId(), id, itemIds);
        return R.ok("排序已保存", null);
    }

    @DeleteMapping("/plans/{id}")
    public R<Void> delete(@PathVariable Long id) {
        planService.delete(UserContext.userId(), id);
        return R.ok("已删除", null);
    }

    @GetMapping("/plans/{id}/risk")
    public R<RiskAssessment> risk(@PathVariable Long id) {
        return R.ok(planService.assess(UserContext.userId(), id));
    }

    /** 导出已保存方案的 Word */
    @GetMapping("/plans/{id}/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id) throws Exception {
        Map<String, Object> detail = planService.detail(UserContext.userId(), id);
        @SuppressWarnings("unchecked")
        List<VolunteerItem> items = (List<VolunteerItem>) detail.get("items");
        VolunteerPlan plan = (VolunteerPlan) detail.get("plan");
        RiskAssessment risk = (RiskAssessment) detail.get("risk");
        Map<String, Object> riskMap = new HashMap<>();
        if (risk != null) {
            riskMap.put("riskLevel", risk.getRiskLevel());
            riskMap.put("rushCount", risk.getRushCount());
            riskMap.put("stableCount", risk.getStableCount());
            riskMap.put("safeCount", risk.getSafeCount());
            riskMap.put("riskText", risk.getRiskText());
        }
        byte[] bytes = wordExportService.exportPlan(plan, items, riskMap);
        String filename = URLEncoder.encode("志愿方案-" + (plan.getName() == null ? id : plan.getName()) + ".docx",
                StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }

    /** 导出当前未保存的志愿列表 */
    @PostMapping("/export")
    public ResponseEntity<byte[]> exportCurrent(@RequestBody Map<String, Object> body) throws Exception {
        @SuppressWarnings("unchecked")
        List<VolunteerItem> items = (List<VolunteerItem>) body.get("items");
        if (items == null || items.isEmpty()) {
            throw BizException.of("没有可导出的志愿");
        }
        VolunteerPlan plan = new VolunteerPlan();
        plan.setName(String.valueOf(body.getOrDefault("name", "临时方案")));
        plan.setProvince(String.valueOf(body.getOrDefault("province", "-")));
        plan.setScore(body.get("score") == null ? null : Integer.valueOf(body.get("score").toString()));
        plan.setRankNo(body.get("rankNo") == null ? null : Integer.valueOf(body.get("rankNo").toString()));
        plan.setSubjects(String.valueOf(body.getOrDefault("subjects", "-")));
        plan.setLevelPref(String.valueOf(body.getOrDefault("levelPref", "-")));
        plan.setMajorPref(String.valueOf(body.getOrDefault("majorPref", "-")));
        plan.setCityPref(String.valueOf(body.getOrDefault("cityPref", "-")));
        int rush = (int) items.stream().filter(i -> "冲".equals(i.getLevelTag())).count();
        int stable = (int) items.stream().filter(i -> "稳".equals(i.getLevelTag())).count();
        int safe = (int) items.stream().filter(i -> "保".equals(i.getLevelTag())).count();
        Map<String, Object> riskMap = new HashMap<>();
        riskMap.put("riskLevel", rush * 1.0 / Math.max(1, items.size()) > 0.45 ? "高" : "中");
        riskMap.put("rushCount", rush);
        riskMap.put("stableCount", stable);
        riskMap.put("safeCount", safe);
        riskMap.put("riskText", "冲刺 " + rush + " 条、稳妥 " + stable + " 条、保底 " + safe + " 条。");
        byte[] bytes = wordExportService.exportPlan(plan, items, riskMap);
        String filename = URLEncoder.encode("志愿方案-" + plan.getName() + ".docx", StandardCharsets.UTF_8)
                .replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }
}
