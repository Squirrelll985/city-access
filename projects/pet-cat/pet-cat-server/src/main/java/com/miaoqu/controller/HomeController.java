package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.Banner;
import com.miaoqu.entity.CatBreed;
import com.miaoqu.entity.CatInfo;
import com.miaoqu.entity.CommunityPost;
import com.miaoqu.entity.Notice;
import com.miaoqu.entity.Product;
import com.miaoqu.entity.ServiceItem;
import com.miaoqu.entity.SysUser;
import com.miaoqu.service.BannerService;
import com.miaoqu.service.CatBreedService;
import com.miaoqu.service.CatInfoService;
import com.miaoqu.service.CommunityPostService;
import com.miaoqu.service.NoticeService;
import com.miaoqu.service.ProductService;
import com.miaoqu.service.ServiceItemService;
import com.miaoqu.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 前台首页与公共数据接口
 */
@RestController
@RequestMapping("/api")
public class HomeController {

    @Autowired
    private BannerService bannerService;
    @Autowired
    private NoticeService noticeService;
    @Autowired
    private CatInfoService catInfoService;
    @Autowired
    private CatBreedService catBreedService;
    @Autowired
    private ProductService productService;
    @Autowired
    private ServiceItemService serviceItemService;
    @Autowired
    private CommunityPostService communityPostService;
    @Autowired
    private SysUserService sysUserService;

    /**
     * 首页聚合数据
     */
    @GetMapping("/home/index")
    public Result<Map<String, Object>> index() {
        Map<String, Object> data = new HashMap<>(16);
        data.put("banners", bannerService.list(Wrappers.<Banner>lambdaQuery()
                .eq(Banner::getStatus, 1).orderByAsc(Banner::getSort)));

        Page<Notice> noticePage = new Page<>(1, 3);
        data.put("notices", noticeService.page(noticePage, Wrappers.<Notice>lambdaQuery()
                .orderByDesc(Notice::getCreateTime)).getRecords());

        Page<CatInfo> catPage = new Page<>(1, 6);
        List<CatInfo> cats = catInfoService.list(Wrappers.<CatInfo>lambdaQuery()
                .eq(CatInfo::getStatus, 0).orderByDesc(CatInfo::getCreateTime).last("limit 6"));
        wrapBreed(cats);
        data.put("cats", cats);

        data.put("products", productService.list(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1).orderByDesc(Product::getSales).last("limit 8")));

        data.put("services", serviceItemService.list(Wrappers.<ServiceItem>lambdaQuery()
                .eq(ServiceItem::getStatus, 1).orderByAsc(ServiceItem::getId).last("limit 6")));

        List<CommunityPost> posts = communityPostService.list(Wrappers.<CommunityPost>lambdaQuery()
                .eq(CommunityPost::getStatus, 1).orderByDesc(CommunityPost::getCreateTime).last("limit 4"));
        fillPostUser(posts);
        data.put("posts", posts);

        Map<String, Object> stat = new HashMap<>(8);
        stat.put("catCount", catInfoService.count(Wrappers.<CatInfo>lambdaQuery().eq(CatInfo::getStatus, 0)));
        stat.put("adoptedCount", catInfoService.count(Wrappers.<CatInfo>lambdaQuery().eq(CatInfo::getStatus, 2)));
        stat.put("userCount", sysUserService.count());
        stat.put("postCount", communityPostService.count(Wrappers.<CommunityPost>lambdaQuery()
                .eq(CommunityPost::getStatus, 1)));
        data.put("statistics", stat);
        return Result.success(data);
    }

    /**
     * 公告列表
     */
    @GetMapping("/notice/list")
    public Result<PageResult<Notice>> noticeList(@RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "10") long size) {
        Page<Notice> p = noticeService.page(new Page<>(page, size),
                Wrappers.<Notice>lambdaQuery().orderByDesc(Notice::getCreateTime));
        return Result.success(PageResult.of(p.getTotal(), p.getRecords(), page, size));
    }

    /**
     * 公告详情
     */
    @GetMapping("/notice/detail/{id}")
    public Result<Notice> noticeDetail(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return Result.success(noticeService.getById(id));
    }

    private void wrapBreed(List<CatInfo> cats) {
        if (cats == null || cats.isEmpty()) {
            return;
        }
        List<Long> ids = cats.stream().map(CatInfo::getBreedId)
                .filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, String> breedMap = catBreedService.listByIds(ids).stream()
                .collect(Collectors.toMap(CatBreed::getId, CatBreed::getName, (a, b) -> a));
        cats.forEach(c -> c.setBreedName(breedMap.get(c.getBreedId())));
    }

    private void fillPostUser(List<CommunityPost> posts) {
        if (posts == null || posts.isEmpty()) {
            return;
        }
        List<Long> ids = posts.stream().map(CommunityPost::getUserId).distinct().collect(Collectors.toList());
        List<SysUser> users = sysUserService.listByIds(ids);
        Map<Long, SysUser> map = users.stream().collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
        posts.forEach(p -> {
            SysUser u = map.get(p.getUserId());
            if (u != null) {
                p.setNickname(u.getNickname());
                p.setAvatar(u.getAvatar());
            }
            p.setImageList(splitImages(p.getImages()));
        });
    }

    static List<String> splitImages(String images) {
        List<String> list = new ArrayList<>();
        if (!StringUtils.hasText(images)) {
            return list;
        }
        for (String s : images.split(",")) {
            if (StringUtils.hasText(s)) {
                list.add(s.trim());
            }
        }
        return list;
    }
}
