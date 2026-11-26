package com.supermarket.forecast.algorithm;

/**
 * 补货参数计算。安全库存按服务水平与需求波动确定，
 * 建议补货量按“目标覆盖期需求 + 安全库存 - 可用库存”计算，
 * 同时给出经济订货批量作为参考。
 */
public final class ReplenishmentCalculator {

    private static final double ORDER_COST = 50.0;
    private static final double HOLDING_RATE = 0.2;

    private ReplenishmentCalculator() {
    }

    /** 计算输入。 */
    public record Input(double avgDailySales,
                        double demandStd,
                        int leadTimeDays,
                        int reviewDays,
                        double serviceZ,
                        int currentStock,
                        int inTransit,
                        int maxStock,
                        double purchasePrice) {
    }

    /** 计算输出。 */
    public record Output(int safetyStock, int reorderPoint, int suggestQty, int eoq) {
    }

    public static Output calc(Input in) {
        double lead = Math.max(in.leadTimeDays(), 1);
        double safety = in.serviceZ() * in.demandStd() * Math.sqrt(lead);
        int safetyStock = (int) Math.ceil(Math.max(0, safety));
        double cover = in.avgDailySales() * (in.leadTimeDays() + in.reviewDays());
        int reorderPoint = (int) Math.ceil(in.avgDailySales() * lead + safetyStock);

        int available = in.currentStock() + in.inTransit();
        int suggest = 0;
        if (available <= reorderPoint) {
            double target = cover + safetyStock;
            suggest = (int) Math.ceil(target - available);
            if (in.maxStock() > 0) {
                suggest = Math.min(suggest, Math.max(0, in.maxStock() - available));
            }
            suggest = Math.max(suggest, 0);
        }

        int eoq = 0;
        if (in.purchasePrice() > 0 && in.avgDailySales() > 0) {
            double annualDemand = in.avgDailySales() * 365;
            eoq = (int) Math.round(Math.sqrt(2 * annualDemand * ORDER_COST
                    / (HOLDING_RATE * in.purchasePrice())));
        }
        return new Output(safetyStock, reorderPoint, suggest, eoq);
    }

    /** 需求标准差，样本不足时按均值的 30% 估计。 */
    public static double demandStd(double[] series) {
        if (series.length < 2) {
            return 0;
        }
        double mean = 0;
        for (double v : series) {
            mean += v;
        }
        mean /= series.length;
        double sum = 0;
        for (double v : series) {
            sum += Math.pow(v - mean, 2);
        }
        double std = Math.sqrt(sum / (series.length - 1));
        return std < 1e-6 ? mean * 0.3 : std;
    }
}
