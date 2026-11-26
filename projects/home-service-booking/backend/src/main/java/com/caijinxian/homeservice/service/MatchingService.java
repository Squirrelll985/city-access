package com.caijinxian.homeservice.service;

import com.caijinxian.homeservice.entity.Provider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MatchingService {
    public List<Map<String, Object>> rank(List<Provider> providers, String category, String area) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Provider provider : providers) {
            if (!Integer.valueOf(1).equals(provider.getAvailable())) {
                continue;
            }
            double skillScore = has(provider.getSkillTags(), category) ? 1.0 : 0.45;
            double ratingScore = provider.getRating() == null ? 0.6 : provider.getRating().doubleValue() / 5.0;
            double areaScore = has(provider.getServiceArea(), area) ? 1.0 : 0.55;
            double availabilityScore = 1.0;
            double score = skillScore * 0.45 + ratingScore * 0.25
                    + areaScore * 0.20 + availabilityScore * 0.10;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("provider", provider);
            item.put("score", Math.round(score * 1000) / 1000.0);
            item.put("reason", "技能、评价、区域和可用性综合评分");
            result.add(item);
        }
        result.sort((left, right) -> Double.compare(
                (Double) right.get("score"), (Double) left.get("score")));
        return result;
    }

    private boolean has(String source, String keyword) {
        return source != null && keyword != null && !keyword.isEmpty() && source.contains(keyword);
    }
}
