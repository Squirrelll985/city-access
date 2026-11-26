package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.entity.LostItem;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.LostItemService;
import com.campus.lostfound.service.UserService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 失物信息管理
 */
@RestController
@RequestMapping("/api/lost")
public class LostItemController {

    @Resource
    private LostItemService lostItemService;

    @Resource
    private UserService userService;

    /**
     * 分页检索失物信息
     */
    @GetMapping
    public Result list(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer size,
                       String keyword, String category, String status) {
        LambdaQueryWrapper<LostItem> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(LostItem::getTitle, keyword)
                    .or().like(LostItem::getDescription, keyword)
                    .or().like(LostItem::getLostLocation, keyword));
        }
        wrapper.eq(StringUtils.hasText(category), LostItem::getCategory, category);
        wrapper.eq(StringUtils.hasText(status), LostItem::getStatus, status);
        wrapper.orderByDesc(LostItem::getCreateTime);
        IPage<LostItem> result = lostItemService.page(new Page<>(page, size), wrapper);
        return Result.ok(result);
    }

    /**
     * 我发布的失物信息
     */
    @GetMapping("/mine")
    public Result mine() {
        LambdaQueryWrapper<LostItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LostItem::getUserId, UserContext.getUserId())
                .orderByDesc(LostItem::getCreateTime);
        return Result.ok(lostItemService.list(wrapper));
    }

    /**
     * 失物详情（含发布人信息）
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        LostItem item = lostItemService.getById(id);
        if (item == null) {
            return Result.error("失物信息不存在");
        }
        Map<String, Object> data = new HashMap<>(4);
        data.put("item", item);
        data.put("publisher", userService.getById(item.getUserId()));
        return Result.ok(data);
    }

    /**
     * 发布失物信息
     */
    @PostMapping
    public Result save(@RequestBody LostItem lostItem) {
        if (!StringUtils.hasText(lostItem.getTitle())) {
            return Result.error("物品标题不能为空");
        }
        lostItem.setItemId(null);
        lostItem.setUserId(UserContext.getUserId());
        lostItem.setStatus("待认领");
        lostItem.setCreateTime(LocalDateTime.now());
        lostItemService.save(lostItem);
        return Result.ok("失物信息发布成功");
    }

    /**
     * 修改失物信息
     */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody LostItem lostItem) {
        LostItem db = lostItemService.getById(id);
        if (db == null) {
            return Result.error("失物信息不存在");
        }
        checkOwner(db.getUserId());
        lostItem.setItemId(id);
        lostItem.setUserId(db.getUserId());
        lostItemService.updateById(lostItem);
        return Result.ok("修改成功");
    }

    /**
     * 删除失物信息
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        LostItem db = lostItemService.getById(id);
        if (db == null) {
            return Result.error("失物信息不存在");
        }
        checkOwner(db.getUserId());
        lostItemService.removeById(id);
        return Result.ok("删除成功");
    }

    private void checkOwner(Long ownerId) {
        if (!UserContext.isAdmin() && !ownerId.equals(UserContext.getUserId())) {
            throw new BusinessException("无权操作他人发布的信息");
        }
    }
}
