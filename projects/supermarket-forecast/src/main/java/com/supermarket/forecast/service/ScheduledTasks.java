package com.supermarket.forecast.service;

import com.supermarket.forecast.entity.Store;
import com.supermarket.forecast.mapper.StoreMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 后台定时任务。每天凌晨刷新一次预测，预警每十分钟扫描一次。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {

    private final StoreMapper storeMapper;
    private final ForecastService forecastService;
    private final ReplenishmentService replenishmentService;
    private final AlertService alertService;

    /** 每天 02:00 重新训练并生成次日开始的七日预测。 */
    @Scheduled(cron = "0 0 2 * * ?")
    public void refreshForecast() {
        List<Store> stores = storeMapper.selectList(null);
        for (Store store : stores) {
            try {
                forecastService.generate(store.getId(), null);
                log.info("门店 {} 预测任务完成", store.getStoreName());
            } catch (Exception e) {
                log.error("门店 {} 预测任务失败", store.getStoreName(), e);
            }
        }
    }

    /** 每天 07:30 生成补货建议。 */
    @Scheduled(cron = "0 30 7 * * ?")
    public void refreshReplenishment() {
        List<Store> stores = storeMapper.selectList(null);
        for (Store store : stores) {
            try {
                replenishmentService.generate(store.getId(), "系统任务");
            } catch (Exception e) {
                log.error("门店 {} 补货计算失败", store.getStoreName(), e);
            }
        }
    }

    /** 每十分钟扫描一次库存预警。 */
    @Scheduled(cron = "${app.alert.cron:0 0/10 * * * ?}")
    public void scanAlerts() {
        List<Store> stores = storeMapper.selectList(null);
        for (Store store : stores) {
            try {
                alertService.scan(store.getId());
            } catch (Exception e) {
                log.error("门店 {} 预警扫描失败", store.getStoreName(), e);
            }
        }
    }

    /** 应用启动后执行一次预警扫描，保证页面数据及时。 */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        log.info("系统启动完成，日期 {}", LocalDate.now());
    }
}
