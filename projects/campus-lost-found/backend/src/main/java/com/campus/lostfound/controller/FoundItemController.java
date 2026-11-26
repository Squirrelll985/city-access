package com.campus.lostfound.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.common.UserContext;
import com.campus.lostfound.entity.FoundItem;
import com.campus.lostfound.service.FoundItemService;
import com.campus.lostfound.service.UserService;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 招领信息管理
 */
@RestController
@RequestMapping("/api/found")
public class FoundItemController {

    @Resource
    private FoundItemService foundItemService;

    @Resource
    private UserService userService;

    /**
     * 分页检索招领信息
     */
    @GetMapping
    public Result list(@RequestParam(defaultValue = "1") Integer page,
                       @RequestParam(defaultValue = "10") Integer size,
                       String keyword, String category, String status) {
        LambdaQueryWrapper<FoundItem> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(FoundItem::getTitle, keyword)
                    .or().like(FoundItem::getDescription, keyword)
                    .or().like(FoundItem::getFoundLocation, keyword));
        }
        wrapper.eq(StringUtils.hasText(category), FoundItem::getCategory, category);
        wrapper.eq(StringUtils.hasText(status), FoundItem::getStatus, status);
        wrapper.orderByDesc(FoundItem::getCreateTime);
        IPage<FoundItem> result = foundItemService.page(new Page<>(page, size), wrapper);
        return Result.ok(result);
    }

    /**
     * 我发布的招领信息
     */
    @GetMapping("/mine")
    public Result mine() {
        LambdaQueryWrapper<FoundItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FoundItem::getUserId, UserContext.getUserId())
                .orderByDesc(FoundItem::getCreateTime);
        return Result.ok(foundItemService.list(wrapper));
    }

    /**
     * 招领详情（含发布人信息）
     */
    @GetMapping("/{id}")
    public Result detail(@PathVariable Long id) {
        FoundItem item = foundItemService.getById(id);
        if (item == null) {
            return Result.error("招领信息不存在");
        }
        Map<String, Object> data = new HashMap<>(4);
        data.put("item", item);
        data.put("publisher", userService.getById(item.getUserId()));
        return Result.ok(data);
    }

    /**
     * 发布招领信息
     */
    @PostMapping
    public Result save(@RequestBody FoundItem foundItem) {
        if (!StringUtils.hasText(foundItem.getTitle())) {
            return Result.error("物品标题不能为空");
        }
        foundItem.setItemId(null);
        foundItem.setUserId(UserContext.getUserId());
        foundItem.setStatus("待认领");
        foundItem.setCreateTime(LocalDateTime.now());
        foundItemService.save(foundItem);
        return Result.ok("招领信息发布成功");
    }

    /**
     * 修改招领信息
     */
    @PutMapping("/{id}")
    public Result update(@PathVariable Long id, @RequestBody FoundItem foundItem) {
        FoundItem db = foundItemService.getById(id);
        if (db == null) {
            return Result.error("招领信息不存在");
        }
        checkOwner(db.getUserId());
        foundItem.setItemId(id);
        foundItem.setUserId(db.getUserId());
        foundItemService.updateById(foundItem);
        return Result.ok("修改成功");
    }

    /**
     * 删除招领信息
     */
    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Long id) {
        FoundItem db = foundItemService.getById(id);
        if (db == null) {
            return Result.error("招领信息不存在");
        }
        checkOwner(db.getUserId());
        foundItemService.removeById(id);
        return Result.ok("删除成功");
    }

    private void checkOwner(Long ownerId) {
        if (!UserContext.isAdmin() && !ownerId.equals(UserContext.getUserId())) {
            throw new BusinessException("无权操作他人发布的信息");
        }
    }
}
