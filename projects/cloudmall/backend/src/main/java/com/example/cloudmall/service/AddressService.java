package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.entity.Address;
import com.example.cloudmall.mapper.AddressMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressMapper addressMapper;

    public List<Address> list(Long userId) {
        return addressMapper.selectList(Wrappers.<Address>lambdaQuery()
                .eq(Address::getUserId, userId)
                .orderByDesc(Address::getIsDefault)
                .orderByDesc(Address::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(Long userId, Address address) {
        if (address.getReceiver() == null || address.getReceiver().isBlank()) {
            throw new BizException("请填写收货人");
        }
        if (address.getPhone() == null || address.getPhone().isBlank()) {
            throw new BizException("请填写联系电话");
        }
        address.setId(null);
        address.setUserId(userId);
        Long count = addressMapper.selectCount(Wrappers.<Address>lambdaQuery().eq(Address::getUserId, userId));
        if (count == null || count == 0) {
            address.setIsDefault(1);
        }
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        if (address.getIsDefault() == null) {
            address.setIsDefault(0);
        }
        addressMapper.insert(address);
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Address address) {
        Address db = addressMapper.selectById(address.getId());
        if (db == null || !db.getUserId().equals(userId)) {
            throw new BizException("收货地址不存在");
        }
        address.setUserId(userId);
        if (address.getIsDefault() != null && address.getIsDefault() == 1) {
            clearDefault(userId);
        }
        addressMapper.updateById(address);
    }

    public void delete(Long userId, Long id) {
        Address db = addressMapper.selectById(id);
        if (db == null || !db.getUserId().equals(userId)) {
            throw new BizException("收货地址不存在");
        }
        addressMapper.deleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long userId, Long id) {
        Address db = addressMapper.selectById(id);
        if (db == null || !db.getUserId().equals(userId)) {
            throw new BizException("收货地址不存在");
        }
        clearDefault(userId);
        db.setIsDefault(1);
        addressMapper.updateById(db);
    }

    private void clearDefault(Long userId) {
        addressMapper.update(null, Wrappers.<Address>lambdaUpdate()
                .eq(Address::getUserId, userId)
                .set(Address::getIsDefault, 0));
    }
}
