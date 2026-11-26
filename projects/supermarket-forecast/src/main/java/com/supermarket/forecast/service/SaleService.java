package com.supermarket.forecast.service;

import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.mapper.SaleOrderMapper;
import com.supermarket.forecast.vo.SaleOrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 销售流水业务。
 */
@Service
@RequiredArgsConstructor
public class SaleService {

    private final SaleOrderMapper orderMapper;

    public PageData<SaleOrderVO> page(long pageNum, long pageSize, Long storeId, String kw,
                                      String startDate, String endDate) {
        return PageData.of(orderMapper.selectOrderPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize),
                storeId, kw, startDate, endDate));
    }
}
