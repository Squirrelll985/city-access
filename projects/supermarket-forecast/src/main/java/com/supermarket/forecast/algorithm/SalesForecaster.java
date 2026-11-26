package com.supermarket.forecast.algorithm;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于星期季节指数的 Holt 线性趋势预测模型。
 *
 * <p>建模过程分三步：先按星期计算季节指数把日销量还原成“去季节”序列，
 * 再对去季节序列做 Holt 双参数指数平滑，最后把季节指数乘回去得到逐日预测值。
 * 平滑系数通过网格搜索在留出的验证集上选出，评价指标为 MAPE 与 RMSE。</p>
 */
public final class SalesForecaster {

    private static final double[] ALPHA_GRID = {0.1, 0.2, 0.3, 0.4, 0.5, 0.6};
    private static final double[] BETA_GRID = {0.02, 0.05, 0.1, 0.2};
    private static final int HOLD_OUT_DAYS = 14;

    private SalesForecaster() {
    }

    /** 单个预测点。 */
    public record ForecastPoint(LocalDate date, int qty, double lower, double upper) {
    }

    /** 预测结果，含模型参数与精度指标。 */
    public record Outcome(String modelName,
                          List<ForecastPoint> points,
                          double mape,
                          double rmse,
                          double wape,
                          double baselineMape,
                          double alpha,
                          double beta,
                          double[] seasonIndex) {
    }

    /**
     * 对一条日销量序列做预测。
     *
     * @param startDate 序列首日
     * @param history   按日排列的历史销量，允许含 0
     * @param horizon   预测天数
     */
    public static Outcome forecast(LocalDate startDate, double[] history, int horizon) {
        int n = history.length;
        if (n < 28) {
            throw new IllegalArgumentException("历史数据不足 28 天，无法建立预测模型");
        }

        // 促销或盘点造成的异常高值在建模前做上侧截断，避免拉高平滑水平项
        double[] clean = winsorize(history);
        int trainSize = n - HOLD_OUT_DAYS;
        double[] train = new double[trainSize];
        System.arraycopy(clean, 0, train, 0, trainSize);

        double[] seasonTrain = seasonIndex(startDate, train);
        double bestAlpha = 0.3;
        double bestBeta = 0.1;
        double bestMape = Double.MAX_VALUE;
        for (double alpha : ALPHA_GRID) {
            for (double beta : BETA_GRID) {
                double[] pred = oneStepForecast(startDate, train, seasonTrain, alpha, beta);
                double mape = mape(train, pred);
                if (mape < bestMape) {
                    bestMape = mape;
                    bestAlpha = alpha;
                    bestBeta = beta;
                }
            }
        }

        double[] fitted = oneStepForecast(startDate, train, seasonTrain, bestAlpha, bestBeta);
        double mape = mape(train, fitted);
        double rmse = rmse(train, fitted);
        double wape = wape(train, fitted);
        double baseline = baselineMape(startDate, train);

        double[] season = seasonIndex(startDate, clean);
        double[] state = runHolt(startDate, clean, season, bestAlpha, bestBeta);
        double level = state[0];
        double trend = state[1];
        double residual = residualStd(startDate, clean, season, bestAlpha, bestBeta);

        List<ForecastPoint> points = new ArrayList<>();
        for (int h = 1; h <= horizon; h++) {
            LocalDate d = startDate.plusDays(n - 1L + h);
            double base = (level + h * trend) * season[weekdayIndex(d)];
            base = Math.max(base, 0);
            double band = 1.65 * residual * Math.sqrt(h);
            points.add(new ForecastPoint(d, (int) Math.round(base),
                    Math.max(0, Math.round(base - band)), Math.round(base + band)));
        }
        return new Outcome("Holt-Winters 星期季节模型", points, mape, rmse, wape, baseline,
                bestAlpha, bestBeta, season);
    }

    /** 上侧截断：超过均值 2.5 倍标准差的观测按该阈值处理。 */
    public static double[] winsorize(double[] series) {
        double mean = 0;
        for (double v : series) {
            mean += v;
        }
        mean /= series.length;
        double sum = 0;
        for (double v : series) {
            sum += Math.pow(v - mean, 2);
        }
        double std = Math.sqrt(sum / series.length);
        double upper = mean + 2.5 * std;
        double[] result = new double[series.length];
        for (int i = 0; i < series.length; i++) {
            result[i] = std > 0 && series[i] > upper ? upper : series[i];
        }
        return result;
    }

    /** 按星期计算季节指数并归一化，使一周均值为 1。 */
    public static double[] seasonIndex(LocalDate startDate, double[] series) {
        double[] sum = new double[7];
        int[] cnt = new int[7];
        double total = 0;
        for (int i = 0; i < series.length; i++) {
            int w = weekdayIndex(startDate.plusDays(i));
            sum[w] += series[i];
            cnt[w]++;
            total += series[i];
        }
        double[] index = new double[7];
        double mean = total / series.length;
        if (mean <= 1e-9) {
            for (int i = 0; i < 7; i++) {
                index[i] = 1.0;
            }
            return index;
        }
        for (int w = 0; w < 7; w++) {
            index[w] = cnt[w] == 0 ? 1.0 : (sum[w] / cnt[w]) / mean;
        }
        double avg = 0;
        for (double v : index) {
            avg += v;
        }
        avg /= 7;
        for (int w = 0; w < 7; w++) {
            index[w] = index[w] / avg;
        }
        return index;
    }

    /** 在训练集上做一步预测，用于参数搜索与精度评价。 */
    private static double[] oneStepForecast(LocalDate start, double[] series, double[] season,
                                            double alpha, double beta) {
        int n = series.length;
        double[] pred = new double[n];
        double[] z = new double[n];
        for (int i = 0; i < n; i++) {
            z[i] = series[i] / season[weekdayIndex(start.plusDays(i))];
        }
        double level = z[0];
        double trend = n > 6 ? (z[6] - z[0]) / 6 : 0;
        pred[0] = series[0];
        for (int i = 1; i < n; i++) {
            double forecastZ = level + trend;
            pred[i] = Math.max(0, forecastZ * season[weekdayIndex(start.plusDays(i))]);
            double prevLevel = level;
            level = alpha * z[i] + (1 - alpha) * forecastZ;
            trend = beta * (level - prevLevel) + (1 - beta) * trend;
        }
        return pred;
    }

    /** 用完整历史更新水平项与趋势项，返回 [level, trend]。 */
    private static double[] runHolt(LocalDate start, double[] series, double[] season,
                                    double alpha, double beta) {
        int n = series.length;
        double level = series[0] / season[weekdayIndex(start)];
        double trend = 0;
        for (int i = 1; i < n; i++) {
            double z = series[i] / season[weekdayIndex(start.plusDays(i))];
            double forecastZ = level + trend;
            double prevLevel = level;
            level = alpha * z + (1 - alpha) * forecastZ;
            trend = beta * (level - prevLevel) + (1 - beta) * trend;
        }
        return new double[]{level, trend};
    }

    private static double residualStd(LocalDate start, double[] series, double[] season,
                                      double alpha, double beta) {
        double[] pred = oneStepForecast(start, series, season, alpha, beta);
        double mean = 0;
        for (double v : pred) {
            mean += v;
        }
        mean /= pred.length;
        double sum = 0;
        for (int i = 0; i < pred.length; i++) {
            sum += Math.pow(series[i] - pred[i], 2);
        }
        return Math.sqrt(sum / pred.length);
    }

    /** 对照模型：7 日加权移动平均，用于说明改进效果。 */
    public static double baselineMape(LocalDate start, double[] series) {
        double[] pred = new double[series.length];
        for (int i = 0; i < series.length; i++) {
            double weightSum = 0;
            double value = 0;
            for (int k = 1; k <= 7 && i - k >= 0; k++) {
                double w = 8 - k;
                value += series[i - k] * w;
                weightSum += w;
            }
            pred[i] = weightSum == 0 ? series[i] : value / weightSum;
        }
        return mape(series, pred);
    }

    /**
     * 平均绝对百分比误差。零销量日无法计算百分比，按惯例剔除后再取平均。
     */
    public static double mape(double[] actual, double[] pred) {
        double sum = 0;
        int cnt = 0;
        for (int i = 0; i < actual.length; i++) {
            if (actual[i] <= 0) {
                continue;
            }
            sum += Math.abs(actual[i] - pred[i]) / actual[i];
            cnt++;
        }
        return cnt == 0 ? 0 : sum / cnt * 100;
    }

    /**
     * 加权绝对百分比误差，用总销量作分母，避免小销量商品误差被放大。
     */
    public static double wape(double[] actual, double[] pred) {
        double errorSum = 0;
        double actualSum = 0;
        for (int i = 0; i < actual.length; i++) {
            errorSum += Math.abs(actual[i] - pred[i]);
            actualSum += actual[i];
        }
        return actualSum <= 0 ? 0 : errorSum / actualSum * 100;
    }

    public static double rmse(double[] actual, double[] pred) {
        double sum = 0;
        for (int i = 0; i < actual.length; i++) {
            sum += Math.pow(actual[i] - pred[i], 2);
        }
        return Math.sqrt(sum / actual.length);
    }

    /** 周一为 0，周日为 6。 */
    public static int weekdayIndex(LocalDate date) {
        return date.getDayOfWeek().getValue() - 1;
    }
}
