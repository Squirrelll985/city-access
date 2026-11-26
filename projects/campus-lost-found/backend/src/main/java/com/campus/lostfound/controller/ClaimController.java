package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.dto.ClaimDTO;
import com.campus.lostfound.entity.ClaimRecord;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.ClaimRecordService;
import com.campus.lostfound.service.FoundItemService;
import com.campus.lostfound.service.LostItemService;
import com.campus.lostfound.service.UserService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 认领管理：申请、我的认领、审核
 */
@RestController
@RequestMapping("/api/claim")
public class ClaimController {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private ClaimRecordService claimRecordService;

    @Resource
    private LostItemService lostItemService;

    @Resource
    private FoundItemService foundItemService;

    @Resource
    private UserService userService;

    /**
     * 提交认领申请
     */
    @PostMapping
    public Result apply(@RequestBody ClaimDTO dto) {
        if (dto.getLostItemId() == null && dto.getFoundItemId() == null) {
            return Result.error("请选择要认领的信息");
        }
        if (dto.getLostItemId() != null && dto.getFoundItemId() != null) {
            return Result.error("一次只能认领一条信息");
        }
        // 防重复申请
        LambdaQueryWrapper<ClaimRecord> exists = new LambdaQueryWrapper<>();
        exists.eq(ClaimRecord::getApplicantId, UserContext.getUserId())
                .eq(ClaimRecord::getStatus, "待审核")
                .eq(dto.getLostItemId() != null, ClaimRecord::getLostItemId, dto.getLostItemId())
                .eq(dto.getFoundItemId() != null, ClaimRecord::getFoundItemId, dto.getFoundItemId());
        if (claimRecordService.count(exists) > 0) {
            return Result.error("你已提交过该信息的认领申请，请等待审核");
        }
        ClaimRecord claim = new ClaimRecord();
        claim.setLostItemId(dto.getLostItemId());
        claim.setFoundItemId(dto.getFoundItemId());
        claim.setClaimDesc(dto.getClaimDesc());
        claim.setApplicantId(UserContext.getUserId());
        claim.setStatus("待审核");
        claim.setApplyTime(LocalDateTime.now());
        claimRecordService.save(claim);
        return Result.ok("认领申请已提交");
    }

    /**
     * 我发起的认领申请
     */
    @GetMapping("/mine")
    public Result mine() {
        LambdaQueryWrapper<ClaimRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClaimRecord::getApplicantId, UserContext.getUserId())
                .orderByDesc(ClaimRecord::getApplyTime);
        return Result.ok(toVoList(claimRecordService.list(wrapper)));
    }

    /**
     * 待我审核的认领申请（管理员可看全部）
     */
    @GetMapping("/audit")
    public Result auditList() {
        if (UserContext.isAdmin()) {
            LambdaQueryWrapper<ClaimRecord> all = new LambdaQueryWrapper<>();
            all.orderByDesc(ClaimRecord::getApplyTime);
            return Result.ok(toVoList(claimRecordService.list(all)));
        }
        List<LostItem> lostList = lostItemService.list(
                new LambdaQueryWrapper<LostItem>().eq(LostItem::getUserId, UserContext.getUserId()));
        List<FoundItem> foundList = foundItemService.list(
                new LambdaQueryWrapper<FoundItem>().eq(FoundItem::getUserId, UserContext.getUserId()));
        List<Long> lostIds = lostList.stream().map(LostItem::getItemId).collect(Collectors.toList());
        List<Long> foundIds = foundList.stream().map(FoundItem::getItemId).collect(Collectors.toList());
        if (lostIds.isEmpty() && foundIds.isEmpty()) {
            return Result.ok(Collections.emptyList());
        }
        LambdaQueryWrapper<ClaimRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> {
            if (!lostIds.isEmpty()) {
                w.in(ClaimRecord::getLostItemId, lostIds);
            }
            if (!lostIds.isEmpty() && !foundIds.isEmpty()) {
                w.or();
            }
            if (!foundIds.isEmpty()) {
                w.in(ClaimRecord::getFoundItemId, foundIds);
            }
        });
        wrapper.orderByDesc(ClaimRecord::getApplyTime);
        return Result.ok(toVoList(claimRecordService.list(wrapper)));
    }

    /**
     * 审核认领申请
     *
     * @param pass true 通过，false 驳回
     */
    @PutMapping("/{id}")
    public Result audit(@PathVariable Long id, @RequestParam Boolean pass) {
        ClaimRecord claim = claimRecordService.getById(id);
        if (claim == null) {
            return Result.error("认领记录不存在");
        }
        if (!"待审核".equals(claim.getStatus())) {
            return Result.error("该申请已处理，请勿重复审核");
        }
        checkAuditPermission(claim);
        claim.setStatus(Boolean.TRUE.equals(pass) ? "已认领" : "已驳回");
        claim.setAuditTime(LocalDateTime.now());
        claimRecordService.updateById(claim);
        if (Boolean.TRUE.equals(pass)) {
            // 认领成功后更新信息状态
            if (claim.getLostItemId() != null) {
                LostItem item = lostItemService.getById(claim.getLostItemId());
                if (item != null) {
                    item.setStatus("已认领");
                    lostItemService.updateById(item);
                }
            }
            if (claim.getFoundItemId() != null) {
                FoundItem item = foundItemService.getById(claim.getFoundItemId());
                if (item != null) {
                    item.setStatus("已认领");
                    foundItemService.updateById(item);
                }
            }
            return Result.ok("审核通过，认领成功");
        }
        return Result.ok("已驳回该申请");
    }

    private void checkAuditPermission(ClaimRecord claim) {
        if (UserContext.isAdmin()) {
            return;
        }
        Long ownerId = null;
        if (claim.getLostItemId() != null) {
            LostItem item = lostItemService.getById(claim.getLostItemId());
            ownerId = item == null ? null : item.getUserId();
        } else if (claim.getFoundItemId() != null) {
            FoundItem item = foundItemService.getById(claim.getFoundItemId());
            ownerId = item == null ? null : item.getUserId();
        }
        if (ownerId == null || !ownerId.equals(UserContext.getUserId())) {
            throw new BusinessException("无权审核该认领申请");
        }
    }

    /**
     * 转成前端好用的结构（带申请人姓名、物品标题）
     */
    private List<Map<String, Object>> toVoList(List<ClaimRecord> list) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ClaimRecord claim : list) {
            Map<String, Object> map = new HashMap<>(16);
            map.put("recordId", claim.getRecordId());
            map.put("lostItemId", claim.getLostItemId());
            map.put("foundItemId", claim.getFoundItemId());
            map.put("applicantId", claim.getApplicantId());
            map.put("claimDesc", claim.getClaimDesc());
            map.put("status", claim.getStatus());
            map.put("applyTime", claim.getApplyTime() == null ? "" : claim.getApplyTime().format(DATE_TIME));
            map.put("auditTime", claim.getAuditTime() == null ? "" : claim.getAuditTime().format(DATE_TIME));
            User user = userService.getById(claim.getApplicantId());
            String name = "";
            if (user != null) {
                name = user.getRealName() != null && !user.getRealName().isEmpty()
                        ? user.getRealName() : user.getUsername();
            }
            map.put("applicantName", name);
            map.put("itemType", claim.getLostItemId() != null ? "lost" : "found");
            Long itemId = claim.getLostItemId() != null ? claim.getLostItemId() : claim.getFoundItemId();
            map.put("itemId", itemId);
            String title = "";
            if (claim.getLostItemId() != null) {
                LostItem item = lostItemService.getById(claim.getLostItemId());
                title = item == null ? "" : item.getTitle();
            } else if (claim.getFoundItemId() != null) {
                FoundItem item = foundItemService.getById(claim.getFoundItemId());
                title = item == null ? "" : item.getTitle();
            }
            map.put("itemTitle", title);
            result.add(map);
        }
        return result;
    }
}
