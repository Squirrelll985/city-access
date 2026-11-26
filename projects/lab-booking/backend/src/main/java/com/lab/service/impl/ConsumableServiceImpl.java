package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BizException;
import com.lab.common.PageResult;
import com.lab.dto.ApplyDTO;
import com.lab.dto.ConsumableDTO;
import com.lab.dto.StockDTO;
import com.lab.entity.Consumable;
import com.lab.entity.ConsumableRecord;
import com.lab.mapper.ConsumableMapper;
import com.lab.mapper.ConsumableRecordMapper;
import com.lab.security.UserContext;
import com.lab.service.ConsumableService;
import com.lab.vo.RecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 耗材实现：CRUD、出入库、学生领用申请
 */
@Service
@RequiredArgsConstructor
public class ConsumableServiceImpl implements ConsumableService {

    private final ConsumableMapper consumableMapper;
    private final ConsumableRecordMapper recordMapper;

    @Override
    public PageResult<Consumable> page(long page, long size, String keyword) {
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<Consumable> p = new Page<>(current, pageSize);

        LambdaQueryWrapper<Consumable> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Consumable::getName, keyword)
                    .or().like(Consumable::getSpec, keyword));
        }
        wrapper.orderByAsc(Consumable::getId);
        return PageResult.of(consumableMapper.selectPage(p, wrapper));
    }

    @Override
    public Consumable create(ConsumableDTO dto) {
        Consumable consumable = new Consumable();
        fillConsumable(consumable, dto);
        consumableMapper.insert(consumable);
        return consumableMapper.selectById(consumable.getId());
    }

    @Override
    public Consumable update(Long id, ConsumableDTO dto) {
        Consumable consumable = getExisting(id);
        Consumable update = new Consumable();
        update.setId(id);
        fillConsumable(update, dto);
        if (update.getWarnStock() == null) {
            update.setWarnStock(consumable.getWarnStock());
        }
        consumableMapper.updateById(update);
        return consumableMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        getExisting(id);
        // 存在出入库记录时禁止删除（数据库外键同样会阻止）
        Long recordCount = recordMapper.selectCount(new LambdaQueryWrapper<ConsumableRecord>()
                .eq(ConsumableRecord::getConsumableId, id));
        if (recordCount != null && recordCount > 0) {
            throw new BizException("该耗材存在出入库记录，无法删除");
        }
        consumableMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RecordVO stock(Long id, StockDTO dto) {
        Consumable consumable = getExisting(id);
        int quantity = dto.getQuantity();
        int oldStock = consumable.getStock() == null ? 0 : consumable.getStock();
        int newStock;
        if ("IN".equals(dto.getType())) {
            newStock = oldStock + quantity;
        } else {
            if (oldStock < quantity) {
                throw new BizException("库存不足，当前库存 " + oldStock);
            }
            newStock = oldStock - quantity;
        }
        Consumable update = new Consumable();
        update.setId(id);
        update.setStock(newStock);
        consumableMapper.updateById(update);

        // 管理员出入库直接生效，记录状态固定为 APPROVED
        ConsumableRecord record = new ConsumableRecord();
        record.setConsumableId(id);
        record.setUserId(UserContext.requireUserId());
        record.setQuantity(quantity);
        record.setType(dto.getType());
        record.setStatus("APPROVED");
        record.setRemark(dto.getRemark());
        record.setApproveBy(UserContext.requireUserId());
        record.setApproveTime(LocalDateTime.now());
        recordMapper.insert(record);
        return recordMapper.selectVoById(record.getId());
    }

    @Override
    public RecordVO apply(ApplyDTO dto) {
        Long userId = UserContext.requireUserId();
        Consumable consumable = getExisting(dto.getConsumableId());
        int stock = consumable.getStock() == null ? 0 : consumable.getStock();
        if (stock < dto.getQuantity()) {
            throw new BizException("库存不足，当前库存 " + stock);
        }
        ConsumableRecord record = new ConsumableRecord();
        record.setConsumableId(dto.getConsumableId());
        record.setUserId(userId);
        record.setQuantity(dto.getQuantity());
        record.setType("OUT");
        record.setStatus("PENDING");
        record.setRemark(dto.getRemark());
        recordMapper.insert(record);
        return recordMapper.selectVoById(record.getId());
    }

    /** DTO -> 实体 */
    private void fillConsumable(Consumable consumable, ConsumableDTO dto) {
        consumable.setName(dto.getName());
        consumable.setSpec(dto.getSpec());
        consumable.setUnit(dto.getUnit());
        consumable.setStock(dto.getStock() == null ? 0 : dto.getStock());
        consumable.setWarnStock(dto.getWarnStock() == null ? 5 : dto.getWarnStock());
        consumable.setImage(dto.getImage());
        consumable.setRemark(dto.getRemark());
    }

    private Consumable getExisting(Long id) {
        Consumable consumable = consumableMapper.selectById(id);
        if (consumable == null) {
            throw new BizException("耗材不存在");
        }
        return consumable;
    }
}
