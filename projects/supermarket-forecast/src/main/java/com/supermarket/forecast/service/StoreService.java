package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.supermarket.forecast.common.BizException;
import com.supermarket.forecast.entity.Store;
import com.supermarket.forecast.mapper.StoreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 门店业务。
 */
@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreMapper storeMapper;

    public List<Store> listAll() {
        return storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getId));
    }

    public Store getById(Long id) {
        return storeMapper.selectById(id);
    }

    public void save(Store store, boolean create) {
        if (store.getStoreName() == null || store.getStoreName().isBlank()) {
            throw new BizException("门店名称不能为空");
        }
        if (create) {
            store.setStatus(store.getStatus() == null ? 1 : store.getStatus());
            storeMapper.insert(store);
        } else {
            storeMapper.updateById(store);
        }
    }
}
