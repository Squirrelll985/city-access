package com.supermarket.forecast.algorithm;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 预测与补货算法的单元测试，覆盖季节指数、预测精度、边界情况与补货量计算。
 */
class SalesForecasterTest {

    private static double[] buildSeries(int days, double base, double weekendBoost, long seed) {
        Random random = new Random(seed);
        double[] series = new double[days];
        for (int i = 0; i < days; i++) {
            LocalDate date = LocalDate.of(2026, 7, 1).plusDays(i);
            double factor = 1 + 0.0006 * i;
            int weekday = date.getDayOfWeek().getValue();
            if (weekday >= 6) {
                factor *= weekendBoost;
            }
            series[i] = Math.max(0, Math.round(base * factor * (0.92 + random.nextDouble() * 0.16)));
        }
        return series;
    }

    @Test
    void seasonIndexShouldCaptureWeekendEffect() {
        LocalDate start = LocalDate.of(2026, 7, 1);
        double[] series = buildSeries(84, 100, 1.3, 7L);
        double[] index = SalesForecaster.seasonIndex(start, series);
        assertEquals(7, index.length);
        double weekdayAvg = (index[0] + index[1] + index[2] + index[3] + index[4]) / 5;
        double weekendAvg = (index[5] + index[6]) / 2;
        assertTrue(weekendAvg > weekdayAvg, "周末季节指数应高于工作日");
        double sum = 0;
        for (double v : index) {
            sum += v;
        }
        assertTrue(Math.abs(sum / 7 - 1.0) < 0.01, "季节指数均值应归一为 1");
    }

    @Test
    void forecastShouldBeatMovingAverageBaseline() {
        LocalDate start = LocalDate.of(2026, 7, 1);
        double[] series = buildSeries(120, 120, 1.35, 11L);
        SalesForecaster.Outcome outcome = SalesForecaster.forecast(start, series, 7);
        assertEquals(7, outcome.points().size());
        assertTrue(outcome.mape() < 15, "MAPE 应低于 15%，实际为 " + outcome.mape());
        assertTrue(outcome.mape() < outcome.baselineMape(), "模型精度应优于加权移动平均对照");
        assertTrue(outcome.points().get(0).qty() > 0);
    }

    @Test
    void forecastPointShouldExposeDateSequence() {
        LocalDate start = LocalDate.of(2026, 8, 1);
        double[] series = buildSeries(60, 30, 1.2, 3L);
        SalesForecaster.Outcome outcome = SalesForecaster.forecast(start, series, 5);
        List<LocalDate> dates = new ArrayList<>();
        for (SalesForecaster.ForecastPoint point : outcome.points()) {
            dates.add(point.date());
        }
        assertEquals(start.plusDays(60), dates.get(0));
        assertEquals(start.plusDays(64), dates.get(4));
    }

    @Test
    void mapeShouldIgnoreBothZeroCase() {
        double[] actual = {0, 10, 20};
        double[] pred = {0, 11, 18};
        double mape = SalesForecaster.mape(actual, pred);
        assertTrue(mape > 9 && mape < 11, "MAPE 应为 10% 左右，实际为 " + mape);
    }

    @Test
    void replenishmentShouldKeepStockAboveReorderPoint() {
        ReplenishmentCalculator.Input input = new ReplenishmentCalculator.Input(
                20.0, 6.0, 2, 7, 1.65, 10, 0, 400, 12.0);
        ReplenishmentCalculator.Output out = ReplenishmentCalculator.calc(input);
        assertTrue(out.safetyStock() > 0);
        assertTrue(out.reorderPoint() > out.safetyStock());
        assertTrue(out.suggestQty() > 0);
        assertTrue(out.eoq() > 0);
    }

    @Test
    void replenishmentShouldNotOrderWhenStockIsEnough() {
        ReplenishmentCalculator.Input input = new ReplenishmentCalculator.Input(
                5.0, 2.0, 2, 7, 1.65, 500, 0, 600, 8.0);
        ReplenishmentCalculator.Output out = ReplenishmentCalculator.calc(input);
        assertEquals(0, out.suggestQty());
    }

    @Test
    void demandStdShouldFallBackWhenSeriesIsFlat() {
        double std = ReplenishmentCalculator.demandStd(new double[]{10, 10, 10, 10});
        assertTrue(std > 0, "常量序列应回退为均值的比例估计");
    }
}
