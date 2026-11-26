package com.lab.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BizException;
import com.lab.common.PageResult;
import com.lab.dto.AuditDTO;
import com.lab.entity.Consumable;
import com.lab.entity.ConsumableRecord;
import com.lab.entity.Notice;
import com.lab.mapper.ConsumableMapper;
import com.lab.mapper.ConsumableRecordMapper;
import com.lab.mapper.NoticeMapper;
import com.lab.security.UserContext;
import com.lab.service.ConsumableRecordService;
import com.lab.vo.RecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 耗材出入库 / 领用记录实现
 */
@Service
@RequiredArgsConstructor
public class ConsumableRecordServiceImpl implements ConsumableRecordService {

    private final ConsumableRecordMapper recordMapper;
    private final ConsumableMapper consumableMapper;
    private final NoticeMapper noticeMapper;

    @Override
    public PageResult<RecordVO> myPage(long page, long size, String status, String type) {
        Long userId = UserContext.requireUserId();
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<RecordVO> p = new Page<>(current, pageSize);
        return PageResult.of(recordMapper.selectVoPage(p, userId, status, type, null));
    }

    @Override
    public PageResult<RecordVO> adminPage(long page, long size, String status, String type, String keyword) {
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        Page<RecordVO> p = new Page<>(current, pageSize);
        return PageResult.of(recordMapper.selectVoPage(p, null, status, type, keyword));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, AuditDTO dto) {
        ConsumableRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new BizException("记录不存在");
        }
        if (!"PENDING".equals(record.getStatus())) {
            throw new BizException("该记录已处理，不能重复审批");
        }
        boolean approve = Boolean.TRUE.equals(dto.getApprove());
        if (!approve && !StringUtils.hasText(dto.getReason())) {
            throw new BizException("请填写驳回原因");
        }

        String consumableName = "耗材";
        Consumable consumable = consumableMapper.selectById(record.getConsumableId());
        if (consumable != null) {
            consumableName = consumable.getName();
        }
        if (approve) {
            if (consumable == null) {
                throw new BizException("耗材不存在，无法审批");
            }
            int stock = consumable.getStock() == null ? 0 : consumable.getStock();
            int quantity = record.getQuantity() == null ? 0 : record.getQuantity();
            if ("OUT".equals(record.getType())) {
                // 出库（领用）通过时校验并扣减库存
                if (stock < quantity) {
                    throw new BizException("库存不足，当前库存 " + stock);
                }
                Consumable update = new Consumable();
                update.setId(consumable.getId());
                update.setStock(stock - quantity);
                consumableMapper.updateById(update);
            } else {
                // 入库通过时增加库存
                Consumable update = new Consumable();
                update.setId(consumable.getId());
                update.setStock(stock + quantity);
                consumableMapper.updateById(update);
            }
            record.setStatus("APPROVED");
        } else {
            record.setStatus("REJECTED");
        }
        record.setAuditRemark(dto.getReason());
        record.setApproveBy(UserContext.requireUserId());
        record.setApproveTime(LocalDateTime.now());
        recordMapper.updateById(record);

        // 审批结果通知申请人
        Notice notice = new Notice();
        notice.setUserId(record.getUserId());
        notice.setTitle(approve ? "耗材领用审批通过" : "耗材领用被驳回");
        String content = "您申请的「" + consumableName + "」" + record.getQuantity() + " 件"
                + (approve ? "已通过审批，请到实验室领取。" : "被驳回，原因：" + dto.getReason());
        notice.setContent(content.length() > 500 ? content.substring(0, 500) : content);
        notice.setType("AUDIT");
        notice.setIsRead(0);
        noticeMapper.insert(notice);
    }
}
