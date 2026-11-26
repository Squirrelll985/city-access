package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.entity.AssessmentAnswer;
import com.gaokao.entity.AssessmentQuestion;
import com.gaokao.entity.AssessmentResult;
import com.gaokao.mapper.AssessmentAnswerMapper;
import com.gaokao.mapper.AssessmentQuestionMapper;
import com.gaokao.mapper.AssessmentResultMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 考生个性分析（性格 + 职业偏好测评）
 * 4 个维度、12 道题，按选项累加得分，组合出 16 种性格类型并推荐专业方向。
 */
@Service
@RequiredArgsConstructor
public class AssessmentService {

    private static final Map<String, Integer> OPTION_SCORE = Map.of(
            "A", 2, "B", 1, "C", 0, "D", -1, "E", -2
    );

    /** 各维度：正向字母 / 反向字母 / 中文名 */
    private static final Map<String, String[]> DIMENSIONS = Map.of(
            "EI", new String[]{"I", "E", "内倾", "外倾"},
            "SN", new String[]{"N", "S", "直觉", "实感"},
            "TF", new String[]{"F", "T", "情感", "思考"},
            "JP", new String[]{"J", "P", "判断", "感知"}
    );

    private final AssessmentQuestionMapper questionMapper;
    private final AssessmentAnswerMapper answerMapper;
    private final AssessmentResultMapper resultMapper;

    public List<AssessmentQuestion> questions() {
        return questionMapper.selectList(Wrappers.<AssessmentQuestion>lambdaQuery()
                .orderByAsc(AssessmentQuestion::getSort));
    }

    /**
     * 提交测评
     *
     * @param answers 题目编号 → 选项（A-E）
     */
    @Transactional(rollbackFor = Exception.class)
    public AssessmentResult submit(Long userId, Map<String, String> answers) {
        List<AssessmentQuestion> questions = questions();
        if (questions.isEmpty()) {
            throw BizException.of("测评题目未初始化");
        }
        if (answers == null || answers.size() < questions.size()) {
            throw BizException.of("请完成全部 " + questions.size() + " 道题目后再提交");
        }

        Map<String, Integer> dimScores = new LinkedHashMap<>();
        dimScores.put("EI", 0);
        dimScores.put("SN", 0);
        dimScores.put("TF", 0);
        dimScores.put("JP", 0);

        List<AssessmentAnswer> records = new ArrayList<>();
        for (AssessmentQuestion q : questions) {
            String option = answers.get(String.valueOf(q.getQuestionNo()));
            if (option == null) {
                throw BizException.of("第 " + q.getQuestionNo() + " 题还没有作答");
            }
            option = option.trim().toUpperCase();
            if (!OPTION_SCORE.containsKey(option)) {
                throw BizException.of("第 " + q.getQuestionNo() + " 题选项不合法");
            }
            int score = OPTION_SCORE.get(option);
            dimScores.merge(q.getDimension(), score, Integer::sum);

            AssessmentAnswer ans = new AssessmentAnswer();
            ans.setUserId(userId);
            ans.setQuestionNo(q.getQuestionNo());
            ans.setOptionCode(option);
            ans.setScore(score);
            records.add(ans);
        }

        // 组合类型
        StringBuilder typeCode = new StringBuilder();
        StringBuilder typeName = new StringBuilder();
        Map<String, String> dimDetail = new LinkedHashMap<>();
        for (String dim : new String[]{"EI", "SN", "TF", "JP"}) {
            String[] meta = DIMENSIONS.get(dim);
            int score = dimScores.getOrDefault(dim, 0);
            boolean positive = score > 0;
            String pole = positive ? meta[0] : (score < 0 ? meta[1] : defaultPole(dim));
            String label = meta[2].equals(pole) || meta[0].equals(pole) ? meta[2] : meta[3];
            typeCode.append(pole);
            if (typeName.length() > 0) {
                typeName.append("·");
            }
            typeName.append(label);
            dimDetail.put(dim, pole);
        }

        AssessmentResult result = new AssessmentResult();
        result.setUserId(userId);
        result.setTypeCode(typeCode.toString());
        result.setTypeName(typeName.toString());
        result.setTraitSummary(traitSummary(typeCode.toString(), typeName.toString()));
        result.setPrefSummary(prefSummary(typeCode.toString()));
        result.setMajorSuggest(majorSuggest(typeCode.toString()));
        result.setDimScores(dimScores.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue())
                .reduce((a, b) -> a + "," + b).orElse(""));
        result.setCreatedAt(java.time.LocalDateTime.now());
        resultMapper.insert(result);

        for (AssessmentAnswer ans : records) {
            ans.setResultId(result.getId());
            answerMapper.insert(ans);
        }
        return result;
    }

    private String defaultPole(String dim) {
        return switch (dim) {
            case "EI" -> "E";
            case "SN" -> "S";
            case "TF" -> "T";
            default -> "J";
        };
    }

    private String traitSummary(String code, String name) {
        String i = code.substring(0, 1);
        String n = code.substring(1, 2);
        String f = code.substring(2, 3);
        String j = code.substring(3, 4);
        StringBuilder sb = new StringBuilder();
        sb.append("你的性格类型是「").append(name).append("」（").append(code).append("）。\n");
        sb.append("· ").append("I".equals(i)
                ? "你更享受独处与深度思考，习惯先把问题想清楚再表达，适合需要长时间专注的事情。"
                : "你从与人互动中获得能量，喜欢边聊边想，在团队协作中往往更活跃。");
        sb.append("\n· ").append("N".equals(n)
                ? "你更关注可能性与整体图景，喜欢新点子，对未来有很多想象。"
                : "你更关注事实与细节，重视经验和可落地的方案，做事踏实。");
        sb.append("\n· ").append("F".equals(f)
                ? "做决定时你会考虑人的感受和价值取向，在意这件事对别人意味着什么。"
                : "做决定时你更看重逻辑与客观证据，习惯先分析利弊再做取舍。");
        sb.append("\n· ").append("J".equals(j)
                ? "你偏好有计划、有节奏地推进事情，清单和截止日期会让你更安心。"
                : "你更能适应变化，喜欢保留选择空间，临时调整对你来说不算负担。");
        return sb.toString();
    }

    private String prefSummary(String code) {
        String i = code.substring(0, 1);
        String n = code.substring(1, 2);
        String f = code.substring(2, 3);
        String j = code.substring(3, 4);
        StringBuilder sb = new StringBuilder();
        sb.append("兴趣倾向：")
                .append("N".equals(n) ? "喜欢探索新领域、概念性强的主题，" : "喜欢具体、可操作、能立刻上手的内容，")
                .append("F".equals(f) ? "对人文、助人、表达类话题更有热情。" : "对原理、结构、效率类话题更有兴趣。")
                .append("\n做事风格：")
                .append("I".equals(i) ? "独立钻研为主，必要时才寻求讨论；" : "边做边交流，从反馈中推进；")
                .append("J".equals(j) ? "先定计划再执行，喜欢把进度握在手里。" : "边走边看，保留调整余地。")
                .append("\n理想生活：")
                .append("P".equals(j) ? "有可以自由支配的时间，做自己真正热爱的事。" : "节奏清晰、目标明确、能持续积累的生活。");
        return sb.toString();
    }

    private String majorSuggest(String code) {
        String n = code.substring(1, 2);
        String f = code.substring(2, 3);
        String majors;
        if ("N".equals(n) && "F".equals(f)) {
            majors = "汉语言文学、心理学、教育学、新闻学、法学、视觉传达设计";
        } else if ("N".equals(n)) {
            majors = "计算机科学与技术、人工智能、数学与应用数学、物理学、软件工程、建筑学";
        } else if ("F".equals(f)) {
            majors = "护理学、学前教育、社会工作、临床医学、旅游管理、工商管理";
        } else {
            majors = "会计学、金融学、统计学、电气工程及其自动化、机械设计制造及其自动化、土木工程";
        }
        return "结合你的性格偏好，以下专业方向可能更契合（仅作参考，需结合选科与院校要求）：\n" + majors;
    }

    public AssessmentResult latest(Long userId) {
        return resultMapper.selectOne(Wrappers.<AssessmentResult>lambdaQuery()
                .eq(AssessmentResult::getUserId, userId)
                .orderByDesc(AssessmentResult::getId)
                .last("limit 1"));
    }

    public List<AssessmentResult> history(Long userId) {
        return resultMapper.selectList(Wrappers.<AssessmentResult>lambdaQuery()
                .eq(AssessmentResult::getUserId, userId)
                .orderByDesc(AssessmentResult::getId)
                .last("limit 10"));
    }
}
