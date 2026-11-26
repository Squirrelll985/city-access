package com.example.studentmanagement.common;

import com.example.studentmanagement.entity.Score;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** 成绩等级 / 绩点计算规则。 */
public final class GradeUtils {

    private GradeUtils() {
    }

    /** 百分制分数转 4.0 绩点。 */
    public static double gradePoint(double score) {
        if (score >= 90) return 4.0;
        if (score >= 85) return 3.7;
        if (score >= 82) return 3.3;
        if (score >= 78) return 3.0;
        if (score >= 75) return 2.7;
        if (score >= 72) return 2.3;
        if (score >= 68) return 2.0;
        if (score >= 64) return 1.5;
        if (score >= 60) return 1.0;
        return 0.0;
    }

    public static String grade(double score) {
        if (score >= 90) return "优秀";
        if (score >= 80) return "良好";
        if (score >= 70) return "中等";
        if (score >= 60) return "及格";
        return "不及格";
    }

    /** 学分加权平均绩点。 */
    public static BigDecimal gpa(List<Score> scores) {
        double creditSum = 0;
        double weighted = 0;
        for (Score score : scores) {
            if (score.getScore() == null) continue;
            double credit = score.getCredit() == null ? 0 : score.getCredit().doubleValue();
            creditSum += credit;
            weighted += gradePoint(score.getScore().doubleValue()) * credit;
        }
        if (creditSum == 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return BigDecimal.valueOf(weighted / creditSum).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal scale(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
