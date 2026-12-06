package com.material.platform.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.material.platform.common.BusinessException;
import com.material.platform.entity.ExpData;
import com.material.platform.entity.ExpProject;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalysisService {

    private final ExpDataService expDataService;
    private final ExpProjectMapper projectMapper;
    private final ObjectMapper objectMapper;

    public Map<String, Object> chartData(Long projectId, String xField, String yField) {
        ExpProject p = projectMapper.selectById(projectId);
        if (p == null) {
            throw new BusinessException("项目不存在");
        }
        if (!p.getCreatorId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException("无权分析该项目");
        }
        List<ExpData> list = expDataService.listByProject(projectId);
        List<Map<String, Object>> points = new ArrayList<>();
        List<BigDecimal> yVals = new ArrayList<>();
        for (ExpData d : list) {
            try {
                Map<String, Object> dj = objectMapper.readValue(d.getDataJson(), new TypeReference<>() {});
                Object xv = "sampleNo".equals(xField) ? d.getSampleNo() : dj.get(xField);
                Object yv = dj.get(yField);
                if (yv == null) {
                    continue;
                }
                BigDecimal ydec = new BigDecimal(yv.toString());
                yVals.add(ydec);
                Map<String, Object> pt = new LinkedHashMap<>();
                pt.put("x", xv);
                pt.put("y", ydec);
                pt.put("sampleNo", d.getSampleNo());
                pt.put("id", d.getId());
                points.add(pt);
            } catch (Exception ignored) {
            }
        }
        BigDecimal[] bounds = iqrBounds(yVals);
        for (Map<String, Object> pt : points) {
            BigDecimal y = (BigDecimal) pt.get("y");
            boolean out = bounds != null && (y.compareTo(bounds[0]) < 0 || y.compareTo(bounds[1]) > 0);
            pt.put("outlier", out);
        }
        Map<String, Object> res = new HashMap<>();
        res.put("points", points);
        if (bounds != null) {
            res.put("lowBound", bounds[0]);
            res.put("highBound", bounds[1]);
        }
        return res;
    }

    /** 简单 IQR 异常区间 */
    private BigDecimal[] iqrBounds(List<BigDecimal> yVals) {
        if (yVals.size() < 4) {
            return null;
        }
        List<BigDecimal> sorted = yVals.stream().sorted().collect(Collectors.toList());
        int n = sorted.size();
        BigDecimal q1 = sorted.get(n / 4);
        BigDecimal q3 = sorted.get(n * 3 / 4);
        BigDecimal iqr = q3.subtract(q1);
        BigDecimal low = q1.subtract(iqr.multiply(new BigDecimal("1.5")));
        BigDecimal high = q3.add(iqr.multiply(new BigDecimal("1.5")));
        return new BigDecimal[]{low, high};
    }
}
