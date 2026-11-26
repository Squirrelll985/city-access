package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.AiChat;
import com.gaokao.entity.AiHotword;
import com.gaokao.entity.Major;
import com.gaokao.entity.SysUser;
import com.gaokao.entity.University;
import com.gaokao.entity.UniversityDorm;
import com.gaokao.mapper.AdmissionScoreMapper;
import com.gaokao.mapper.AiChatMapper;
import com.gaokao.mapper.AiHotwordMapper;
import com.gaokao.mapper.MajorMapper;
import com.gaokao.mapper.SysUserMapper;
import com.gaokao.mapper.UniversityDormMapper;
import com.gaokao.mapper.UniversityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * AI 志愿助手「小志」
 * 优先走 DeepSeek 大模型（带数据库检索到的参考资料），
 * 未配置密钥 / 调用失败时自动回退到本地规则检索，保证离线可用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private static final Pattern NUMBER = Pattern.compile("(\\d{4,6})");

    private final UniversityMapper collegeMapper;
    private final AdmissionScoreMapper scoreMapper;
    private final UniversityDormMapper dormMapper;
    private final MajorMapper majorMapper;
    private final AiChatMapper chatMapper;
    private final AiHotwordMapper hotwordMapper;
    private final SysUserMapper userMapper;
    private final com.gaokao.mapper.ScoreRankMapper scoreRankMapper;
    private final DeepSeekClient deepSeekClient;

    public String chat(Long userId, String question) {
        String q = question == null ? "" : question.trim();
        String answer;
        if (deepSeekClient.isEnabled()) {
            try {
                answer = deepSeekClient.chat(buildSystemPrompt(userId, q), q);
            } catch (Exception e) {
                log.warn("DeepSeek 调用失败，回退本地检索: {}", e.getMessage());
                answer = answer(userId, q) + "\n\n（AI 服务暂时不可用，以上是系统本地检索的结果）";
            }
        } else {
            answer = answer(userId, q);
        }
        AiChat chat = new AiChat();
        chat.setUserId(userId);
        chat.setQuestion(q);
        chat.setAnswer(answer);
        chatMapper.insert(chat);
        return answer;
    }

    /** 组织系统提示词：角色约束 + 数据库检索到的参考资料 */
    private String buildSystemPrompt(Long userId, String q) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是「小志」，BSUS 学生-高校对接志愿填报系统的 AI 志愿助手。\n")
                .append("回答要求：\n")
                .append("1. 用中文，口语化、分点作答，控制在 300 字以内，不要长篇大论；\n")
                .append("2. 只使用下面【参考资料】中的院校、分数、位次数据，资料里没有的内容不要编造；\n")
                .append("3. 涉及院校推荐时给出院校名 + 冲/稳/保判断，并提醒用户用系统生成完整 96 条方案；\n")
                .append("4. 必须提醒：分数与位次为示例数据，正式填报以各省考试院公布为准；\n")
                .append("5. 不承诺录取结果，不做绝对化保证。\n\n");

        String context = buildContext(userId, q);
        if (!context.isBlank()) {
            sb.append("【参考资料】\n").append(context).append("\n");
        }
        return sb.toString();
    }

    /** 从数据库检索与问题相关的资料（用户信息 / 位次表 / 院校分数线 / 宿舍 / 政策） */
    private String buildContext(Long userId, String q) {
        StringBuilder ctx = new StringBuilder();
        String province = "浙江";
        SysUser user = null;
        if (userId != null) {
            user = userMapper.selectById(userId);
            if (user != null && StringUtils.hasText(user.getProvince())) {
                province = user.getProvince();
            }
        }
        if (user != null) {
            ctx.append("考生省份：").append(province)
                    .append("；分数：").append(user.getScore() == null ? "未填" : user.getScore())
                    .append("；位次：").append(user.getRankNo() == null ? "未填" : user.getRankNo())
                    .append("；选科：").append(StringUtils.hasText(user.getSubjects()) ? user.getSubjects() : "未填")
                    .append("\n");
        } else {
            ctx.append("（未登录用户，默认参考省份：").append(province).append("）\n");
        }

        // 问题里出现院校名 → 补充该校近三年分数线与宿舍
        University college = findCollege(q);
        if (college != null) {
            ctx.append("\n院校：").append(college.getName())
                    .append("（").append(college.getProvince()).append("，").append(college.getLevel())
                    .append("，").append(college.getType()).append("）\n");
            List<AdmissionScore> scores = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                    .eq(AdmissionScore::getUniversityId, college.getId())
                    .eq(AdmissionScore::getProvince, province)
                    .eq(AdmissionScore::getSubjectGroup, "物理类")
                    .isNull(AdmissionScore::getMajorId)
                    .orderByAsc(AdmissionScore::getYear));
            for (AdmissionScore s : scores) {
                ctx.append("  ").append(s.getYear()).append(" 年最低分 ").append(s.getMinScore())
                        .append("，位次 ").append(s.getMinRank()).append("\n");
            }
            List<UniversityDorm> dorms = dormMapper.selectList(Wrappers.<UniversityDorm>lambdaQuery()
                    .eq(UniversityDorm::getUniversityId, college.getId()).last("limit 3"));
            for (UniversityDorm d : dorms) {
                ctx.append("  宿舍：").append(d.getRoomType()).append("，").append(d.getBedCount())
                        .append(" 人间，").append(d.getPrice()).append(" 元/年，")
                        .append(d.getHasAircon() != null && d.getHasAircon() == 1 ? "有空调" : "无空调")
                        .append("，").append(d.getHasPrivateBath() != null && d.getHasPrivateBath() == 1 ? "独立卫浴" : "公共卫浴")
                        .append("\n");
            }
        }

        // 问题涉及位次/分数 → 补充位次对照表与附近院校
        Matcher m = NUMBER.matcher(q);
        Integer num = m.find() ? Integer.valueOf(m.group(1)) : null;
        if (num != null) {
            if (q.contains("位次")) {
                ctx.append("\n位次 ").append(num).append(" 附近可参考的院校（").append(province).append(" 2025 物理类）：\n");
                List<AdmissionScore> near = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                        .eq(AdmissionScore::getProvince, province)
                        .eq(AdmissionScore::getYear, 2025)
                        .eq(AdmissionScore::getSubjectGroup, "物理类")
                        .isNull(AdmissionScore::getMajorId)
                        .between(AdmissionScore::getMinRank, (int) (num * 0.6), (int) (num * 2.5))
                        .orderByAsc(AdmissionScore::getMinRank)
                        .last("limit 200"));
                // 均匀取样，保证冲 / 稳 / 保都有样本
                if (near.size() > 24) {
                    List<AdmissionScore> sampled = new java.util.ArrayList<>();
                    for (int i = 0; i < 18; i++) {
                        sampled.add(near.get((int) Math.round(i * (near.size() - 1) / 17.0)));
                    }
                    near = sampled;
                }
                List<Long> ids = near.stream().map(AdmissionScore::getUniversityId).distinct().toList();
                if (!ids.isEmpty()) {
                    var names = collegeMapper.selectBatchIds(ids).stream()
                            .collect(Collectors.toMap(University::getId, University::getName));
                    for (AdmissionScore s : near) {
                        double ratio = s.getMinRank() * 1.0 / num;
                        String tag = ratio < 0.9 ? "冲" : ratio < 1.25 ? "稳" : "保";
                        ctx.append("  ").append(names.get(s.getUniversityId()))
                                .append("（").append(tag).append("）最低分 ").append(s.getMinScore())
                                .append("，位次 ").append(s.getMinRank()).append("\n");
                    }
                }
            } else if (num >= 300 && num <= 750) {
                var rankRow = scoreRankMapper.selectList(Wrappers.<com.gaokao.entity.ScoreRank>lambdaQuery()
                        .eq(com.gaokao.entity.ScoreRank::getProvince, province)
                        .eq(com.gaokao.entity.ScoreRank::getYear, 2025)
                        .eq(com.gaokao.entity.ScoreRank::getSubjectGroup, "物理类")
                        .le(com.gaokao.entity.ScoreRank::getScore, num)
                        .orderByDesc(com.gaokao.entity.ScoreRank::getScore)
                        .last("limit 1"));
                if (!rankRow.isEmpty()) {
                    ctx.append("\n").append(province).append(" 2025 物理类 ").append(num)
                            .append(" 分对应位次约 ").append(rankRow.get(0).getCumulative()).append(" 名\n");
                }
            }
        }

        // 问题涉及专业 → 补充相关专业
        if (q.contains("专业") || q.contains("选科")) {
            var wrapper = Wrappers.<Major>lambdaQuery();
            if (q.contains("物理")) {
                wrapper.like(Major::getSubjectRequire, "物理");
            } else if (q.contains("历史")) {
                wrapper.like(Major::getSubjectRequire, "历史");
            }
            List<Major> majors = majorMapper.selectList(wrapper.last("limit 20"));
            if (!majors.isEmpty()) {
                ctx.append("\n相关专业：")
                        .append(majors.stream().map(Major::getName).collect(Collectors.joining("、")))
                        .append("\n");
            }
        }
        return ctx.toString();
    }

    private String answer(Long userId, String q) {
        String province = "浙江";
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null && StringUtils.hasText(user.getProvince())) {
                province = user.getProvince();
            }
        }

        // 1. 宿舍相关
        if (q.contains("宿舍")) {
            University college = findCollege(q);
            if (college != null) {
                return dormAnswer(college);
            }
            return """
                    宿舍情况可以这样查：
                    1）进入「院校查询」，搜索学校名称，点进院校详情；
                    2）在「宿舍条件」页签里能看到几人间、住宿费、有没有空调 / 独立卫浴 / 热水器，还有示意图。
                    如果你告诉我具体学校名字，我也可以直接帮你查。""";
        }

        // 2. 位次推荐：“位次 50000 可以报哪些学校”
        Matcher m = NUMBER.matcher(q);
        Integer num = m.find() ? Integer.valueOf(m.group(1)) : null;
        if (q.contains("位次") && num != null) {
            return rankRecommend(province, num);
        }

        // 3. 分数 → 位次换算
        if ((q.contains("分数") || q.contains("多少分")) && num != null && num >= 100 && num <= 750) {
            return scoreToRank(province, num);
        }

        // 4. 选科 / 专业
        if (q.contains("选科") || q.contains("专业") || q.contains("物理") || q.contains("历史")) {
            return majorAnswer(q);
        }

        // 5. 冲稳保 / 梯度
        if (q.contains("冲稳保") || q.contains("梯度") || q.contains("分配")) {
            return """
                    冲稳保的常见比例是 3:4:3：
                    · 冲刺（约 30%）：往年位次比你好 10%~25% 的院校，冲一冲但不指望全中；
                    · 稳妥（约 40%）：往年位次和你接近的院校，是录取主力；
                    · 保底（约 30%）：往年位次明显低于你的院校，确保有学上。
                    系统在「个性化志愿填报」里会按位次自动分档并给出占比提醒，你还可以按拖拽调整顺序。""";
        }

        // 6. 院校名匹配
        University college = findCollege(q);
        if (college != null) {
            return collegeAnswer(college);
        }

        // 7. 兜底
        return """
                我是志愿助手小志，可以帮你：
                · 按位次推荐院校（例：位次 50000 可以报哪些学校）
                · 分数换算位次（例：650 分大概什么位次）
                · 专业与选科（例：选科物理可以报什么专业）
                · 冲稳保怎么分配
                · 某所学校怎么样、宿舍条件如何
                你可以点下面的热门问题，或者直接把问题发给我。""";
    }

    private University findCollege(String q) {
        List<University> list = collegeMapper.selectList(Wrappers.<University>lambdaQuery()
                .select(University::getId, University::getName, University::getProvince,
                        University::getCity, University::getLevel, University::getType,
                        University::getIs985, University::getIs211, University::getIntro)
                .last("limit 2000"));
        return list.stream()
                .filter(u -> u.getName() != null && q.contains(u.getName()))
                .max((a, b) -> Integer.compare(a.getName().length(), b.getName().length()))
                .orElse(null);
    }

    private String rankRecommend(String province, int rank) {
        int low = (int) (rank * 0.7);
        int high = (int) (rank * 1.4);
        List<AdmissionScore> scores = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                .eq(AdmissionScore::getProvince, province)
                .eq(AdmissionScore::getYear, 2025)
                .eq(AdmissionScore::getSubjectGroup, "物理类")
                .isNull(AdmissionScore::getMajorId)
                .between(AdmissionScore::getMinRank, low, high)
                .orderByAsc(AdmissionScore::getMinRank)
                .last("limit 300"));
        if (scores.isEmpty()) {
            return "在" + province + " 2025 年数据里没有找到位次 " + rank + " 附近的院校，换个位次或省份试试。";
        }
        List<Long> ids = scores.stream().map(AdmissionScore::getUniversityId).distinct().toList();
        var collegeMap = collegeMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(University::getId, u -> u));
        List<AdmissionScore> picked = scores.stream().limit(8).toList();
        StringBuilder sb = new StringBuilder();
        sb.append("位次 ").append(rank).append("，在").append(province)
                .append(" 2025 年投档数据里，可以考虑这几所（按位次由高到低）：\n");
        for (int i = 0; i < picked.size(); i++) {
            AdmissionScore s = picked.get(i);
            University u = collegeMap.get(s.getUniversityId());
            if (u == null) continue;
            double ratio = s.getMinRank() * 1.0 / rank;
            String tag = ratio < 0.9 ? "冲" : ratio < 1.25 ? "稳" : "保";
            sb.append(i + 1).append(". ").append(u.getName())
                    .append("（").append(tag).append("）")
                    .append(" 最低分 ").append(s.getMinScore())
                    .append("，位次 ").append(s.getMinRank()).append("\n");
        }
        sb.append("\n想要完整的 96 条方案，去「个性化志愿填报」填一下位次，一键生成就行。");
        return sb.toString();
    }

    private String scoreToRank(String province, int score) {
        var rankRows = scoreRankMapper.selectList(Wrappers.<com.gaokao.entity.ScoreRank>lambdaQuery()
                .eq(com.gaokao.entity.ScoreRank::getProvince, province)
                .eq(com.gaokao.entity.ScoreRank::getYear, 2025)
                .eq(com.gaokao.entity.ScoreRank::getSubjectGroup, "物理类")
                .le(com.gaokao.entity.ScoreRank::getScore, score)
                .orderByDesc(com.gaokao.entity.ScoreRank::getScore)
                .last("limit 1"));
        if (rankRows.isEmpty()) {
            return "没有查到 " + province + " 2025 年 " + score + " 分的位次数据。";
        }
        com.gaokao.entity.ScoreRank r = rankRows.get(0);
        return province + " 2025 年物理类 " + score + " 分，累计位次约 " + r.getCumulative()
                + " 名（同分约 " + r.getPersonCount() + " 人）。你可以拿这个位次去「个性化志愿填报」生成方案。";
    }

    private String majorAnswer(String q) {
        String req = q.contains("物理") ? "物理" : q.contains("历史") ? "历史" : null;
        var wrapper = Wrappers.<Major>lambdaQuery();
        if (req != null) {
            wrapper.like(Major::getSubjectRequire, req);
        }
        List<Major> majors = majorMapper.selectList(wrapper.last("limit 200"));
        if (majors.isEmpty()) {
            return "没有匹配到专业，换个说法试试。";
        }
        String list = majors.stream().limit(12).map(Major::getName).collect(Collectors.joining("、"));
        return "根据检索，相关的专业有：" + list + " 等。\n" +
                "专业的具体选科要求、单科限制可以到「院校查询 → 院校详情 → 专业设置」里查看。";
    }

    private String dormAnswer(University college) {
        List<UniversityDorm> dorms = dormMapper.selectList(Wrappers.<UniversityDorm>lambdaQuery()
                .eq(UniversityDorm::getUniversityId, college.getId()));
        if (dorms.isEmpty()) {
            return college.getName() + " 暂时还没有录入宿舍信息，可以在「院校详情」页面查看其他信息。";
        }
        StringBuilder sb = new StringBuilder(college.getName()).append(" 的宿舍情况：\n");
        for (UniversityDorm d : dorms) {
            sb.append("· ").append(d.getRoomType())
                    .append("，").append(d.getBedCount()).append(" 人间")
                    .append("，住宿费 ").append(d.getPrice()).append(" 元/年")
                    .append("，").append(d.getHasAircon() != null && d.getHasAircon() == 1 ? "有空调" : "无空调")
                    .append("，").append(d.getHasPrivateBath() != null && d.getHasPrivateBath() == 1 ? "独立卫浴" : "公共卫浴")
                    .append("\n");
        }
        sb.append("以上为示例数据，具体以学校安排为准。");
        return sb.toString();
    }

    private String collegeAnswer(University c) {
        List<AdmissionScore> scores = scoreMapper.selectList(Wrappers.<AdmissionScore>lambdaQuery()
                .eq(AdmissionScore::getUniversityId, c.getId())
                .eq(AdmissionScore::getSubjectGroup, "物理类")
                .isNull(AdmissionScore::getMajorId)
                .orderByAsc(AdmissionScore::getYear));
        StringBuilder sb = new StringBuilder();
        sb.append(c.getName()).append("（").append(c.getProvince()).append(" ").append(c.getCity()).append("）\n");
        if (c.getIs985() != null && c.getIs985() == 1) sb.append("· 985 / ");
        if (c.getIs211() != null && c.getIs211() == 1) sb.append("211 / ");
        sb.append(c.getLevel() == null ? "" : c.getLevel()).append(" / ").append(c.getType()).append("\n");
        if (!scores.isEmpty()) {
            sb.append("· 近三年物理类投档线：\n");
            for (AdmissionScore s : scores) {
                sb.append("  ").append(s.getYear()).append(" 年 ").append(s.getMinScore())
                        .append(" 分，位次 ").append(s.getMinRank()).append("\n");
            }
        }
        sb.append("详细专业、宿舍、招生简章可以在院校详情页查看。");
        return sb.toString();
    }

    public List<AiHotword> hotwords() {
        return hotwordMapper.selectList(Wrappers.<AiHotword>lambdaQuery()
                .orderByAsc(AiHotword::getSort).last("limit 12"));
    }

    public void clickHotword(Long id) {
        AiHotword word = hotwordMapper.selectById(id);
        if (word != null) {
            word.setClickCount((word.getClickCount() == null ? 0 : word.getClickCount()) + 1);
            hotwordMapper.updateById(word);
        }
    }
}
