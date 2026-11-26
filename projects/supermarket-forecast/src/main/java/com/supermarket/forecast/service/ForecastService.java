package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.algorithm.SalesForecaster;
import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.entity.ForecastResult;
import com.supermarket.forecast.mapper.ForecastResultMapper;
import com.supermarket.forecast.mapper.SalesDailyMapper;
import com.supermarket.forecast.vo.ForecastVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 销量预测业务。负责读取日销量、调用预测模型、保存预测结果，
 * 并把历史值与预测值整理成前端图表所需的结构。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ForecastService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");
    private static final String[] WEEK_NAMES = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private final SalesDailyMapper salesDailyMapper;
    private final ForecastResultMapper forecastMapper;

    @Value("${app.forecast.history-days:120}")
    private int historyDays;

    @Value("${app.forecast.horizon-days:7}")
    private int horizonDays;

    public PageData<ForecastVO> page(long pageNum, long pageSize, Long storeId, Long productId) {
        Page<ForecastVO> page = forecastMapper.selectForecastPage(
                new Page<>(pageNum, pageSize), storeId, productId);
        page.getRecords().forEach(f -> f.setWeekday(WEEK_NAMES[SalesForecaster.weekdayIndex(f.getForecastDate())]));
        return PageData.of(page);
    }

    /**
     * 生成预测。productId 为空时对该门店全部有销量数据的商品批量预测。
     */
    @Transactional
    public Map<String, Object> generate(Long storeId, Long productId) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(historyDays - 1L);
        List<Map<String, Object>> rows = salesDailyMapper.selectRange(storeId, start.toString(), end.toString());

        Map<Long, double[]> seriesMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long pid = toLong(row.get("productId"));
            if (pid == null) {
                continue;
            }
            if (productId != null && !productId.equals(pid)) {
                continue;
            }
            LocalDate date = toDate(row.get("date"));
            if (date == null) {
                continue;
            }
            int idx = (int) ChronoUnit.DAYS.between(start, date);
            if (idx < 0 || idx >= historyDays) {
                continue;
            }
            double[] arr = seriesMap.computeIfAbsent(pid, k -> new double[historyDays]);
            arr[idx] = toDouble(row.get("qty"));
        }

        int productCount = 0;
        double mapeSum = 0;
        int mapeCount = 0;
        long totalQty = 0;
        List<Map.Entry<Long, double[]>> entries = new ArrayList<>(seriesMap.entrySet());
        entries.sort(Comparator.comparingLong(Map.Entry::getKey));
        for (Map.Entry<Long, double[]> entry : entries) {
            double[] series = entry.getValue();
            double sum = 0;
            for (double v : series) {
                sum += v;
            }
            if (sum < 5) {
                continue;
            }
            try {
                SalesForecaster.Outcome outcome = SalesForecaster.forecast(start, series, horizonDays);
                forecastMapper.deleteByStoreProduct(storeId, entry.getKey());
                for (SalesForecaster.ForecastPoint point : outcome.points()) {
                    ForecastResult result = new ForecastResult();
                    result.setStoreId(storeId);
                    result.setProductId(entry.getKey());
                    result.setForecastDate(point.date());
                    result.setForecastQty(point.qty());
                    result.setLowerBound(BigDecimal.valueOf(point.lower()).setScale(2, RoundingMode.HALF_UP));
                    result.setUpperBound(BigDecimal.valueOf(point.upper()).setScale(2, RoundingMode.HALF_UP));
                    result.setModelName(outcome.modelName());
                    result.setMape(BigDecimal.valueOf(outcome.mape()).setScale(2, RoundingMode.HALF_UP));
                    result.setWape(BigDecimal.valueOf(outcome.wape()).setScale(2, RoundingMode.HALF_UP));
                    result.setRmse(BigDecimal.valueOf(outcome.rmse()).setScale(2, RoundingMode.HALF_UP));
                    result.setCreateTime(LocalDateTime.now());
                    forecastMapper.insert(result);
                    totalQty += point.qty();
                }
                productCount++;
                mapeSum += outcome.mape();
                mapeCount++;
            } catch (Exception e) {
                log.warn("商品 {} 预测失败：{}", entry.getKey(), e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productCount", productCount);
        result.put("forecastDays", horizonDays);
        result.put("totalQty", totalQty);
        result.put("avgMape", mapeCount == 0 ? 0 : round(mapeSum / mapeCount, 2));
        result.put("historyDays", historyDays);
        return result;
    }

    /**
     * 单商品的图表数据：最近 60 天实际销量与未来预测值。
     */
    public Map<String, Object> chartData(Long storeId, Long productId) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(59);
        List<Map<String, Object>> rows = salesDailyMapper.selectProductSeries(
                storeId, productId, start.toString(), end.toString());
        Map<String, Double> actual = new HashMap<>();
        for (Map<String, Object> row : rows) {
            LocalDate d = toDate(row.get("date"));
            if (d != null) {
                actual.put(d.toString(), toDouble(row.get("qty")));
            }
        }

        List<String> labels = new ArrayList<>();
        List<Integer> history = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            LocalDate d = start.plusDays(i);
            labels.add(d.format(DAY));
            history.add(actual.getOrDefault(d.toString(), 0.0).intValue());
        }

        List<ForecastVO> forecasts = forecastMapper.selectByStoreProduct(storeId, productId);
        List<String> forecastLabels = new ArrayList<>();
        List<Integer> forecastQty = new ArrayList<>();
        List<Integer> lower = new ArrayList<>();
        List<Integer> upper = new ArrayList<>();
        for (ForecastVO f : forecasts) {
            forecastLabels.add(f.getForecastDate().format(DAY));
            forecastQty.add(f.getForecastQty());
            lower.add(f.getLowerBound() == null ? f.getForecastQty() : f.getLowerBound().intValue());
            upper.add(f.getUpperBound() == null ? f.getForecastQty() : f.getUpperBound().intValue());
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("labels", labels);
        data.put("history", history);
        data.put("forecastLabels", forecastLabels);
        data.put("forecast", forecastQty);
        data.put("lower", lower);
        data.put("upper", upper);
        data.put("model", forecasts.isEmpty() ? "-" : forecasts.get(0).getModelName());
        data.put("mape", forecasts.isEmpty() ? 0 : forecasts.get(0).getMape());
        data.put("rmse", forecasts.isEmpty() ? 0 : forecasts.get(0).getRmse());
        data.put("weekdayIndex", weekdayIndex(storeId, productId));
        return data;
    }

    /** 星期季节指数，用于说明周末效应。 */
    public List<Map<String, Object>> weekdayIndex(Long storeId, Long productId) {
        List<Map<String, Object>> rows = salesDailyMapper.selectWeekdayIndex(storeId, productId, 60);
        double[] value = new double[7];
        double[] count = new double[7];
        for (Map<String, Object> row : rows) {
            int w = (int) toDouble(row.get("weekday"));
            if (w >= 0 && w < 7) {
                value[w] = toDouble(row.get("avgQty"));
                count[w] = 1;
            }
        }
        double sum = 0;
        int cnt = 0;
        for (double v : value) {
            sum += v;
            if (v > 0) {
                cnt++;
            }
        }
        double mean = cnt == 0 ? 0 : sum / cnt;
        List<Map<String, Object>> list = new ArrayList<>();
        for (int w = 0; w < 7; w++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", WEEK_NAMES[w]);
            item.put("value", mean == 0 || count[w] == 0 ? 0 : round(value[w] / mean, 2));
            list.add(item);
        }
        return list;
    }

    /**
     * 模型对比：在相同训练集上比较本模型与加权移动平均对照模型的误差。
     */
    public Map<String, Object> compare(Long storeId) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(historyDays - 1L);
        List<Map<String, Object>> rows = salesDailyMapper.selectRange(storeId, start.toString(), end.toString());
        Map<Long, double[]> seriesMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long pid = toLong(row.get("productId"));
            LocalDate date = toDate(row.get("date"));
            if (pid == null || date == null) {
                continue;
            }
            int idx = (int) ChronoUnit.DAYS.between(start, date);
            if (idx >= 0 && idx < historyDays) {
                seriesMap.computeIfAbsent(pid, k -> new double[historyDays])[idx] = toDouble(row.get("qty"));
            }
        }
        double mapeSum = 0;
        double baselineSum = 0;
        double wapeSum = 0;
        int count = 0;
        for (double[] series : seriesMap.values()) {
            double sum = 0;
            for (double v : series) {
                sum += v;
            }
            if (sum < 5) {
                continue;
            }
            SalesForecaster.Outcome outcome = SalesForecaster.forecast(start, series, horizonDays);
            mapeSum += outcome.mape();
            baselineSum += outcome.baselineMape();
            wapeSum += outcome.wape();
            count++;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("skuCount", count);
        map.put("modelMape", count == 0 ? 0 : round(mapeSum / count, 2));
        map.put("baselineMape", count == 0 ? 0 : round(baselineSum / count, 2));
        map.put("modelWape", count == 0 ? 0 : round(wapeSum / count, 2));
        map.put("improvement", count == 0 ? 0 : round((baselineSum - mapeSum) / baselineSum * 100, 2));
        return map;
    }

    public Map<String, Object> summary(Long storeId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("skuCount", forecastMapper.countByStore(storeId));
        map.put("accurateCount", forecastMapper.countAccurate(storeId));
        map.put("avgMape", forecastMapper.avgMape(storeId));
        map.put("avgWape", forecastMapper.avgWape(storeId));
        map.put("dailyQty", forecastMapper.sumForecastByStore(storeId));
        map.put("mapeRank", forecastMapper.selectMapeRank(storeId, 8));
        return map;
    }

    private static double round(double v, int scale) {
        return BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP).doubleValue();
    }

    private static Long toLong(Object o) {
        return o == null ? null : ((Number) o).longValue();
    }

    private static double toDouble(Object o) {
        return o == null ? 0 : ((Number) o).doubleValue();
    }

    private static LocalDate toDate(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof LocalDate localDate) {
            return localDate;
        }
        if (o instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (o instanceof java.util.Date date) {
            return date.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        }
        return LocalDate.parse(o.toString().substring(0, 10));
    }
}
