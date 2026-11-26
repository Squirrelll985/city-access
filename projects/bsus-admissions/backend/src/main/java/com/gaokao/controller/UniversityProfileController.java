package com.gaokao.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.R;
import com.gaokao.entity.AdmissionBrochure;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.CollegeContact;
import com.gaokao.entity.CollegeMajor;
import com.gaokao.entity.EnrollmentPlan;
import com.gaokao.entity.Major;
import com.gaokao.entity.University;
import com.gaokao.entity.UniversityDorm;
import com.gaokao.mapper.AdmissionBrochureMapper;
import com.gaokao.mapper.CollegeContactMapper;
import com.gaokao.mapper.CollegeMajorMapper;
import com.gaokao.mapper.EnrollmentPlanMapper;
import com.gaokao.mapper.MajorMapper;
import com.gaokao.security.PublicApi;
import com.gaokao.service.AdmissionScoreService;
import com.gaokao.service.DormService;
import com.gaokao.service.UniversityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 院校详情三级页面聚合：基本信息 + 专业 + 历年分数线 + 宿舍 + 招生简章 + 联系方式 + 招生计划
 */
@RestController
@RequestMapping("/api/university")
@RequiredArgsConstructor
public class UniversityProfileController {

    private final UniversityService universityService;
    private final DormService dormService;
    private final AdmissionScoreService scoreService;
    private final MajorMapper majorMapper;
    private final CollegeMajorMapper collegeMajorMapper;
    private final AdmissionBrochureMapper brochureMapper;
    private final CollegeContactMapper contactMapper;
    private final EnrollmentPlanMapper planMapper;

    @PublicApi
    @GetMapping("/{id}/profile")
    public R<Map<String, Object>> profile(@PathVariable Long id,
                                          @RequestParam(required = false) String province) {
        University university = universityService.getById(id);
        List<UniversityDorm> dorms = dormService.listByUniversity(id);

        List<CollegeMajor> cmList = collegeMajorMapper.selectList(Wrappers.<CollegeMajor>lambdaQuery()
                .eq(CollegeMajor::getCollegeId, id));
        Map<Long, Major> majorMap = cmList.isEmpty() ? Map.of()
                : majorMapper.selectBatchIds(cmList.stream().map(CollegeMajor::getMajorId).distinct().toList())
                .stream().collect(Collectors.toMap(Major::getId, m -> m, (a, b) -> a));
        List<CollegeMajor> majors = new ArrayList<>();
        for (CollegeMajor cm : cmList) {
            Major m = majorMap.get(cm.getMajorId());
            if (m == null) {
                continue;
            }
            cm.setMajorName(m.getName());
            cm.setCategory(m.getCategory());
            cm.setSubjectRequire(m.getSubjectRequire());
            cm.setDegree(m.getDegree());
            cm.setIntro(m.getIntro());
            majors.add(cm);
        }

        String provinceFilter = (province == null || province.isBlank()) ? "浙江" : province;
        List<AdmissionScore> allScores = scoreService.trend(id, null, null);
        List<String> provinces = allScores.stream()
                .map(AdmissionScore::getProvince)
                .filter(p -> p != null && !p.isBlank())
                .distinct().sorted().toList();
        List<AdmissionScore> scores = allScores.stream()
                .filter(s -> provinceFilter.equals(s.getProvince()))
                .toList();
        List<AdmissionBrochure> brochures = brochureMapper.selectList(Wrappers.<AdmissionBrochure>lambdaQuery()
                .eq(AdmissionBrochure::getCollegeId, id).orderByDesc(AdmissionBrochure::getYear));
        CollegeContact contact = contactMapper.selectOne(Wrappers.<CollegeContact>lambdaQuery()
                .eq(CollegeContact::getCollegeId, id).last("limit 1"));
        List<EnrollmentPlan> plans = planMapper.selectList(Wrappers.<EnrollmentPlan>lambdaQuery()
                .eq(EnrollmentPlan::getCollegeId, id).eq(EnrollmentPlan::getYear, 2025)
                .orderByDesc(EnrollmentPlan::getPlanNum).last("limit 12"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("university", university);
        result.put("dorms", dorms);
        result.put("majors", majors);
        result.put("scores", scores);
        result.put("provinces", provinces);
        result.put("province", provinceFilter);
        result.put("brochures", brochures);
        result.put("contact", contact);
        result.put("plans", plans);
        return R.ok(result);
    }
}
