package com.example.lifeaccounting.service;

import com.example.lifeaccounting.config.AiProperties;
import com.example.lifeaccounting.dto.AiParseRequest;
import com.example.lifeaccounting.entity.Budget;
import com.example.lifeaccounting.entity.Category;
import com.example.lifeaccounting.entity.Recommendation;
import com.example.lifeaccounting.mapper.AiMapper;
import com.example.lifeaccounting.mapper.BudgetMapper;
import com.example.lifeaccounting.mapper.CategoryMapper;
import com.example.lifeaccounting.mapper.StatisticsMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AiService {
    private final AiMapper aiMapper;
    private final StatisticsMapper statisticsMapper;
    private final BudgetMapper budgetMapper;
    private final CategoryMapper categoryMapper;
    private final AiProperties aiProperties;
    private final DoubaoChatClient doubaoChatClient;

    public AiService(AiMapper aiMapper, StatisticsMapper statisticsMapper, BudgetMapper budgetMapper, CategoryMapper categoryMapper, AiProperties aiProperties, DoubaoChatClient doubaoChatClient) {
        this.aiMapper = aiMapper;
        this.statisticsMapper = statisticsMapper;
        this.budgetMapper = budgetMapper;
        this.categoryMapper = categoryMapper;
        this.aiProperties = aiProperties;
        this.doubaoChatClient = doubaoChatClient;
    }

    public Map<String, Object> parse(Long userId, AiParseRequest request) {
        String content = request.content() == null ? "" : request.content();
        String type = guessType(content);
        String categoryName = guessCategory(content, type);
        Category category = matchCategory(userId, categoryName, type);
        Map<String, Object> result = Map.of(
                "type", type,
                "amount", extractAmount(content),
                "categoryId", category == null ? "" : category.getId(),
                "categoryName", category == null ? categoryName : category.getName(),
                "transactionDate", guessDate(content).toString(),
                "merchant", guessMerchant(content),
                "note", content,
                "source", "AI",
                "manualCategory", false
        );
        aiMapper.insertParseLog(userId, request.inputType() == null ? "TEXT" : request.inputType(), content, toJson(result));
        return result;
    }

    public List<Recommendation> recommendations(Long userId) {
        String month = YearMonth.now().toString();
        BigDecimal income = statisticsMapper.sumByType(userId, "INCOME", month);
        BigDecimal expense = statisticsMapper.sumByType(userId, "EXPENSE", month);
        List<Budget> budgets = budgetMapper.findByUserId(userId, month);
        List<Recommendation> recommendations = new ArrayList<>();

        if (expense.compareTo(income) > 0) {
            recommendations.add(toRecommendation(userId, "本月支出高于收入", "本月收入 ¥" + income + "，支出 ¥" + expense + "，建议先减少非必要消费，避免月底现金流紧张。"));
        }

        if (budgets.isEmpty()) {
            recommendations.add(toRecommendation(userId, "建议设置月度预算", "你还没有设置本月预算。建议先设置总预算，再为餐饮、交通等高频分类设置分类预算。"));
        }

        for (Budget budget : budgets) {
            BigDecimal percent = usagePercent(budget);
            if (percent == null || budget.getAlertThreshold() == null || percent.compareTo(budget.getAlertThreshold()) < 0) {
                continue;
            }
            String categoryName = budget.getCategoryName() == null ? "总预算" : budget.getCategoryName();
            recommendations.add(toRecommendation(userId, categoryName + "预算需要关注", categoryName + "预算使用率已达 " + percent + "% ，建议复盘近期消费并控制后续支出。"));
        }

        List<Map<String, Object>> categoryStats = statisticsMapper.category(userId);
        if (!categoryStats.isEmpty()) {
            Map<String, Object> top = categoryStats.get(0);
            recommendations.add(toRecommendation(userId, "复盘最高消费分类", "当前最高消费分类是“" + top.get("name") + "”，累计支出 ¥" + top.get("value") + "，可以优先检查这里是否有可优化空间。"));
        }

        if (recommendations.isEmpty()) {
            recommendations.add(toRecommendation(userId, "本月财务状态平稳", "目前收支和预算没有明显风险，建议保持记账习惯，并每周复盘一次分类支出。"));
        }
        return recommendations;
    }

    public Map<String, String> chat(Long userId, String question) {
        String value = question == null ? "" : question;
        String month = YearMonth.now().toString();
        BigDecimal income = statisticsMapper.sumByType(userId, "INCOME", month);
        BigDecimal expense = statisticsMapper.sumByType(userId, "EXPENSE", month);
        BigDecimal balance = income.subtract(expense);
        List<Budget> budgets = budgetMapper.findByUserId(userId, month);
        List<Map<String, Object>> categoryStats = statisticsMapper.category(userId);
        String answer = useRemoteAi()
                ? doubaoChatClient.chat(buildSystemPrompt(month, income, expense, balance, budgets, categoryStats), value)
                : mockChatAnswer(value, income, expense, balance, budgets, categoryStats);
        aiMapper.insertChatMessage(userId, "USER", question);
        aiMapper.insertChatMessage(userId, "ASSISTANT", answer);
        return Map.of("answer", answer);
    }

    private boolean useRemoteAi() {
        return ("deepseek".equalsIgnoreCase(aiProperties.getProvider()) || "doubao".equalsIgnoreCase(aiProperties.getProvider())) && doubaoChatClient.isConfigured();
    }

    private String mockChatAnswer(String value, BigDecimal income, BigDecimal expense, BigDecimal balance, List<Budget> budgets, List<Map<String, Object>> categoryStats) {
        if (containsAny(value, "哪里", "分类", "最多", "花得最多")) {
            return categoryStats.isEmpty() ? "目前还没有支出分类数据。你可以先添加几笔账单，我再帮你分析哪里花得最多。" : "当前花得最多的是“" + categoryStats.get(0).get("name") + "”，累计支出 ¥" + categoryStats.get(0).get("value") + "。建议优先复盘这个分类。";
        } else if (containsAny(value, "预算", "超支", "预警", "风险")) {
            return budgetRiskAnswer(budgets);
        } else if (containsAny(value, "建议", "省钱", "优化")) {
            return savingAdvice(categoryStats, budgets);
        } else if (containsAny(value, "收入", "支出", "结余", "本月")) {
            return "本月收入 ¥" + income + "，支出 ¥" + expense + "，结余 ¥" + balance + "。" + (balance.compareTo(BigDecimal.ZERO) < 0 ? "当前支出超过收入，建议减少非必要消费。" : "当前结余为正，可以继续保持。");
        }
        return "我可以帮你看本月收支、最高消费分类、预算风险和省钱建议。当前本月收入 ¥" + income + "，支出 ¥" + expense + "，结余 ¥" + balance + "。";
    }

    private String buildSystemPrompt(String month, BigDecimal income, BigDecimal expense, BigDecimal balance, List<Budget> budgets, List<Map<String, Object>> categoryStats) {
        return "你是生活记账助手。请只根据下面提供的用户财务上下文回答，不要编造不存在的账单、预算或分类。" +
                "回答使用中文，简洁、具体，必要时给出可执行建议。\n" +
                "月份：" + month + "\n" +
                "收入：¥" + income + "\n" +
                "支出：¥" + expense + "\n" +
                "结余：¥" + balance + "\n" +
                "预算：" + budgetContext(budgets) + "\n" +
                "分类支出排行：" + categoryContext(categoryStats);
    }

    private String budgetContext(List<Budget> budgets) {
        if (budgets.isEmpty()) {
            return "暂无预算";
        }
        List<String> values = new ArrayList<>();
        for (Budget budget : budgets) {
            String name = budget.getCategoryName() == null ? "总预算" : budget.getCategoryName();
            BigDecimal percent = usagePercent(budget);
            values.add(name + "：预算 ¥" + budget.getAmount() + "，已用 ¥" + budget.getUsedAmount() + (percent == null ? "" : "，使用率 " + percent + "%"));
        }
        return String.join("；", values);
    }

    private String categoryContext(List<Map<String, Object>> categoryStats) {
        if (categoryStats.isEmpty()) {
            return "暂无分类支出数据";
        }
        List<String> values = new ArrayList<>();
        for (int i = 0; i < Math.min(categoryStats.size(), 5); i++) {
            Map<String, Object> item = categoryStats.get(i);
            values.add(item.get("name") + " ¥" + item.get("value"));
        }
        return String.join("；", values);
    }

    private Recommendation toRecommendation(Long userId, String title, String content) {
        Recommendation recommendation = new Recommendation();
        recommendation.setUserId(userId);
        recommendation.setTitle(title);
        recommendation.setContent(content);
        recommendation.setStatus("NEW");
        return recommendation;
    }

    private BigDecimal usagePercent(Budget budget) {
        if (budget.getAmount() == null || budget.getAmount().compareTo(BigDecimal.ZERO) <= 0 || budget.getUsedAmount() == null) {
            return null;
        }
        return budget.getUsedAmount().multiply(BigDecimal.valueOf(100)).divide(budget.getAmount(), 2, RoundingMode.HALF_UP);
    }

    private String budgetRiskAnswer(List<Budget> budgets) {
        List<String> risks = new ArrayList<>();
        for (Budget budget : budgets) {
            BigDecimal percent = usagePercent(budget);
            if (percent != null && budget.getAlertThreshold() != null && percent.compareTo(budget.getAlertThreshold()) >= 0) {
                risks.add((budget.getCategoryName() == null ? "总预算" : budget.getCategoryName()) + "使用率 " + percent + "%");
            }
        }
        return risks.isEmpty() ? "当前没有超过预警阈值的预算。" : "这些预算需要关注：" + String.join("；", risks) + "。";
    }

    private String savingAdvice(List<Map<String, Object>> categoryStats, List<Budget> budgets) {
        String top = categoryStats.isEmpty() ? "高频消费" : "“" + categoryStats.get(0).get("name") + "”";
        return budgetRiskAnswer(budgets) + " 建议本周优先控制" + top + "，减少临时性小额支出，并给每个高频分类设置预算上限。";
    }

    private boolean containsAny(String value, String... keywords) {
        for (String keyword : keywords) {
            if (value.contains(keyword)) return true;
        }
        return false;
    }

    private String extractAmount(String text) {
        var matcher = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(text == null ? "" : text);
        return matcher.find() ? matcher.group(1) : "0";
    }

    private String guessType(String text) {
        return containsAny(text, "工资", "奖金", "收入", "转入", "收款", "报销") ? "INCOME" : "EXPENSE";
    }

    private String guessCategory(String text, String type) {
        if ("INCOME".equals(type)) {
            if (containsAny(text, "奖金", "绩效")) return "奖金";
            return "工资";
        }
        if (containsAny(text, "饭", "餐", "咖啡", "奶茶", "早餐", "午饭", "晚饭")) return "餐饮";
        if (containsAny(text, "地铁", "打车", "公交", "高铁", "车票")) return "交通";
        if (containsAny(text, "房租", "水电", "物业")) return "住房";
        if (containsAny(text, "电影", "游戏", "演出", "娱乐")) return "娱乐";
        if (containsAny(text, "买", "购物", "淘宝", "京东", "超市")) return "购物";
        return "其他";
    }

    private Category matchCategory(Long userId, String categoryName, String type) {
        return categoryMapper.findByUserId(userId).stream()
                .filter(category -> categoryName.equals(category.getName()) && type.equals(category.getType()))
                .findFirst()
                .orElse(null);
    }

    private LocalDate guessDate(String text) {
        if (text.contains("前天")) return LocalDate.now().minusDays(2);
        if (text.contains("昨天")) return LocalDate.now().minusDays(1);
        return LocalDate.now();
    }

    private String guessMerchant(String text) {
        String[] merchants = {"星巴克", "瑞幸", "麦当劳", "肯德基", "淘宝", "京东", "美团", "滴滴"};
        for (String merchant : merchants) {
            if (text.contains(merchant)) return merchant;
        }
        return "";
    }

    private String toJson(Map<String, Object> result) {
        return "{\"type\":\"" + result.get("type") + "\",\"amount\":\"" + result.get("amount") + "\",\"categoryName\":\"" + result.get("categoryName") + "\",\"transactionDate\":\"" + result.get("transactionDate") + "\",\"note\":\"" + result.get("note") + "\"}";
    }
}
