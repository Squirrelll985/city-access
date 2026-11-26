package com.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.BusinessException;
import com.blog.common.PageResult;
import com.blog.dto.ArticleDtos;
import com.blog.entity.Article;
import com.blog.entity.ArticleTag;
import com.blog.entity.Category;
import com.blog.entity.Tag;
import com.blog.entity.User;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.TagMapper;
import com.blog.mapper.UserMapper;
import com.blog.util.CacheService;
import com.blog.util.HtmlSanitizer;
import com.blog.util.SensitiveWordFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 文章业务：前台查询、后台管理、缓存与统计。
 */
@Service
@RequiredArgsConstructor
public class ArticleService {

    private static final Logger log = LoggerFactory.getLogger(ArticleService.class);

    private static final String DETAIL_KEY = "blog:article:detail:";

    private static final String HOT_KEY = "blog:article:hot:";

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ArticleMapper articleMapper;

    private final CategoryMapper categoryMapper;

    private final TagMapper tagMapper;

    private final ArticleTagMapper articleTagMapper;

    private final UserMapper userMapper;

    private final CacheService cacheService;

    private final SensitiveWordFilter sensitiveWordFilter;

    private final AsyncLogService asyncLogService;

    private final ObjectMapper objectMapper;

    // ---------------------------------------------------------------- 查询

    public PageResult<ArticleDtos.ArticleListVO> pagePublic(long page, long size, Long categoryId,
                                                            Long tagId, String keyword,
                                                            Integer year, Integer month) {
        LambdaQueryWrapper<Article> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Article::getStatus, 2);
        if (!applyCommonFilters(wrapper, categoryId, tagId, keyword, year, month)) {
            return PageResult.empty(page, size);
        }
        wrapper.orderByDesc(Article::getIsTop).orderByDesc(Article::getPublishTime);
        Page<Article> result = articleMapper.selectPage(new Page<>(page, size), wrapper);
        return new PageResult<>(toVOList(result.getRecords()), result.getTotal(), page, size);
    }

    public PageResult<ArticleDtos.ArticleListVO> pageAdmin(long page, long size, Long categoryId, Long tagId,
                                                           String keyword, Integer status) {
        LambdaQueryWrapper<Article> wrapper = Wrappers.lambdaQuery();
        if (status != null) {
            wrapper.eq(Article::getStatus, status);
        }
        if (!applyKeywordOnly(wrapper, keyword)
                || (tagId != null && !applyTagFilter(wrapper, tagId))) {
            return PageResult.empty(page, size);
        }
        if (categoryId != null) {
            wrapper.eq(Article::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Article::getCreateTime);
        Page<Article> result = articleMapper.selectPage(new Page<>(page, size), wrapper);
        return new PageResult<>(toVOList(result.getRecords()), result.getTotal(), page, size);
    }

    public ArticleDtos.ArticleDetailVO detail(Long id, boolean adminView, Long userId,
                                              String ip, String userAgent, String referer) {
        String cacheKey = DETAIL_KEY + id;
        if (!adminView) {
            String cached = cacheService.get(cacheKey);
            if (cached != null) {
                try {
                    return objectMapper.readValue(cached, ArticleDtos.ArticleDetailVO.class);
                } catch (Exception e) {
                    log.warn("文章缓存解析失败，回源数据库：{}", e.getMessage());
                }
            }
        }

        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(404, "文章不存在或已删除");
        }
        if (!adminView && !Objects.equals(article.getStatus(), 2)) {
            throw new BusinessException(404, "文章不存在或未发布");
        }

        articleMapper.update(null, Wrappers.<Article>lambdaUpdate()
                .eq(Article::getArticleId, id)
                .setSql("view_count = view_count + 1"));
        article.setViewCount(article.getViewCount() == null ? 1 : article.getViewCount() + 1);

        ArticleDtos.ArticleDetailVO vo = toDetailVO(article);
        if (!adminView) {
            asyncLogService.recordVisit(id, userId, ip, userAgent, referer);
            try {
                cacheService.set(cacheKey, objectMapper.writeValueAsString(vo), 600);
            } catch (Exception e) {
                log.warn("写入文章缓存失败：{}", e.getMessage());
            }
        }
        return vo;
    }

    public List<ArticleDtos.HotArticleVO> hot(int limit) {
        String key = HOT_KEY + limit;
        String cached = cacheService.get(key);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached,
                        objectMapper.getTypeFactory().constructCollectionType(List.class,
                                ArticleDtos.HotArticleVO.class));
            } catch (Exception ignored) {
                // 缓存损坏时回源
            }
        }
        List<Article> articles = articleMapper.selectList(Wrappers.<Article>lambdaQuery()
                .eq(Article::getStatus, 2)
                .orderByDesc(Article::getViewCount)
                .last("LIMIT " + Math.max(1, Math.min(limit, 20))));
        List<ArticleDtos.HotArticleVO> list = articles.stream().map(a -> {
            ArticleDtos.HotArticleVO vo = new ArticleDtos.HotArticleVO();
            vo.setArticleId(a.getArticleId());
            vo.setTitle(a.getTitle());
            vo.setViewCount(a.getViewCount());
            return vo;
        }).collect(Collectors.toList());
        try {
            cacheService.set(key, objectMapper.writeValueAsString(list), 300);
        } catch (Exception ignored) {
            // 缓存失败不影响主流程
        }
        return list;
    }

    public List<ArticleDtos.ArchiveItem> archives() {
        List<Article> articles = articleMapper.selectList(Wrappers.<Article>lambdaQuery()
                .select(Article::getArticleId, Article::getPublishTime)
                .eq(Article::getStatus, 2)
                .isNotNull(Article::getPublishTime)
                .orderByDesc(Article::getPublishTime));
        Map<String, ArticleDtos.ArchiveItem> grouped = new LinkedHashMap<>();
        for (Article article : articles) {
            String key = article.getPublishTime().format(MONTH_FORMAT);
            ArticleDtos.ArchiveItem item = grouped.computeIfAbsent(key, k -> {
                ArticleDtos.ArchiveItem archive = new ArticleDtos.ArchiveItem();
                archive.setYear(article.getPublishTime().getYear());
                archive.setMonth(article.getPublishTime().getMonthValue());
                archive.setCount(0L);
                return archive;
            });
            item.setCount(item.getCount() + 1);
        }
        return new ArrayList<>(grouped.values());
    }

    // ---------------------------------------------------------------- 写入

    @Transactional(rollbackFor = Exception.class)
    public Long create(ArticleDtos.ArticleRequest request, Long authorId) {
        validate(request);
        Article article = new Article();
        applyRequest(article, request);
        article.setAuthorId(authorId);
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setCommentCount(0);
        if (Objects.equals(request.getStatus(), 2)) {
            article.setPublishTime(LocalDateTime.now());
        }
        articleMapper.insert(article);
        saveTags(article.getArticleId(), request.getTagIds());
        clearCache(article.getArticleId());
        return article.getArticleId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ArticleDtos.ArticleRequest request) {
        validate(request);
        Article exists = articleMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Article article = new Article();
        article.setArticleId(id);
        applyRequest(article, request);
        if (Objects.equals(request.getStatus(), 2) && exists.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        articleMapper.updateById(article);
        articleTagMapper.deleteByArticleId(id);
        saveTags(id, request.getTagIds());
        clearCache(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Article exists = articleMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException(404, "文章不存在");
        }
        articleTagMapper.deleteByArticleId(id);
        articleMapper.deleteById(id);
        clearCache(id);
    }

    public void changeStatus(Long id, Integer status) {
        if (status == null || status < 0 || status > 3) {
            throw new BusinessException(400, "非法的状态值");
        }
        Article exists = articleMapper.selectById(id);
        if (exists == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Article update = new Article();
        update.setArticleId(id);
        update.setStatus(status);
        if (status == 2 && exists.getPublishTime() == null) {
            update.setPublishTime(LocalDateTime.now());
        }
        articleMapper.updateById(update);
        clearCache(id);
    }

    public void changeTop(Long id, Integer isTop) {
        Article update = new Article();
        update.setArticleId(id);
        update.setIsTop(Objects.equals(isTop, 1) ? 1 : 0);
        articleMapper.updateById(update);
        clearCache(id);
    }

    public int like(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null || !Objects.equals(article.getStatus(), 2)) {
            throw new BusinessException(404, "文章不存在");
        }
        articleMapper.update(null, Wrappers.<Article>lambdaUpdate()
                .eq(Article::getArticleId, id)
                .setSql("like_count = like_count + 1"));
        clearCache(id);
        return (article.getLikeCount() == null ? 0 : article.getLikeCount()) + 1;
    }

    // ---------------------------------------------------------------- 内部

    private void validate(ArticleDtos.ArticleRequest request) {
        Category category = categoryMapper.selectById(request.getCategoryId());
        if (category == null) {
            throw new BusinessException(400, "所选分类不存在");
        }
        String plain = HtmlSanitizer.plainText(request.getContent());
        if (plain.length() < 5) {
            throw new BusinessException(400, "正文内容过短，请至少输入 5 个字符");
        }
        String hit = sensitiveWordFilter.firstHit(request.getTitle() + " " + plain);
        if (hit != null) {
            throw new BusinessException(400, "内容包含敏感词：" + hit);
        }
    }

    private void applyRequest(Article article, ArticleDtos.ArticleRequest request) {
        String content = HtmlSanitizer.clean(request.getContent());
        article.setTitle(request.getTitle().trim());
        article.setContent(content);
        String summary = request.getSummary();
        if (summary == null || summary.isBlank()) {
            String plain = HtmlSanitizer.plainText(content);
            summary = plain.length() > 120 ? plain.substring(0, 120) : plain;
        }
        article.setSummary(summary.trim());
        article.setCoverImage(request.getCoverImage());
        article.setCategoryId(request.getCategoryId());
        article.setStatus(request.getStatus() == null ? 0 : request.getStatus());
        article.setIsTop(Objects.equals(request.getIsTop(), 1) ? 1 : 0);
    }

    private void saveTags(Long articleId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        Set<Long> distinct = tagIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        for (Long tagId : distinct) {
            if (tagMapper.selectById(tagId) != null) {
                articleTagMapper.insertOne(articleId, tagId);
            }
        }
    }

    private boolean applyCommonFilters(LambdaQueryWrapper<Article> wrapper, Long categoryId, Long tagId,
                                       String keyword, Integer year, Integer month) {
        if (categoryId != null) {
            wrapper.eq(Article::getCategoryId, categoryId);
        }
        if (!applyTagFilter(wrapper, tagId)) {
            return false;
        }
        if (!applyKeywordOnly(wrapper, keyword)) {
            return false;
        }
        if (year != null) {
            wrapper.apply("YEAR(publish_time) = {0}", year);
        }
        if (month != null) {
            wrapper.apply("MONTH(publish_time) = {0}", month);
        }
        return true;
    }

    private boolean applyTagFilter(LambdaQueryWrapper<Article> wrapper, Long tagId) {
        if (tagId == null) {
            return true;
        }
        List<Long> articleIds = articleTagMapper.selectArticleIdsByTag(tagId);
        if (articleIds.isEmpty()) {
            return false;
        }
        wrapper.in(Article::getArticleId, articleIds);
        return true;
    }

    /**
     * 关键词检索：优先使用 MySQL 全文索引（ngram 分词），失败时回退到模糊匹配。
     */
    private boolean applyKeywordOnly(LambdaQueryWrapper<Article> wrapper, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String kw = keyword.trim().replace("\"", " ").replace("'", " ").replace("\\", " ");
        if (kw.isBlank()) {
            return true;
        }
        if (kw.length() >= 2) {
            wrapper.apply("MATCH(title, content) AGAINST({0} IN NATURAL LANGUAGE MODE)", kw);
        } else {
            wrapper.like(Article::getTitle, kw);
        }
        return true;
    }

    private void clearCache(Long articleId) {
        cacheService.delete(DETAIL_KEY + articleId);
        cacheService.delete(HOT_KEY + 5);
        cacheService.delete(HOT_KEY + 10);
    }

    private ArticleDtos.ArticleDetailVO toDetailVO(Article article) {
        ArticleDtos.ArticleDetailVO vo = new ArticleDtos.ArticleDetailVO();
        fillBase(vo, article);
        Category category = article.getCategoryId() == null ? null : categoryMapper.selectById(article.getCategoryId());
        if (category != null) {
            vo.setCategoryName(category.getName());
        }
        User author = article.getAuthorId() == null ? null : userMapper.selectById(article.getAuthorId());
        if (author != null) {
            vo.setAuthorName(author.getNickname() == null ? author.getUsername() : author.getNickname());
        }
        List<Long> tagIds = articleTagMapper.selectTagIds(article.getArticleId());
        if (!tagIds.isEmpty()) {
            vo.setTags(tagMapper.selectBatchIds(tagIds).stream().map(Tag::getName).collect(Collectors.toList()));
        }
        vo.setContent(article.getContent());
        if (article.getPublishTime() != null) {
            Article prev = articleMapper.selectOne(Wrappers.<Article>lambdaQuery()
                    .eq(Article::getStatus, 2)
                    .lt(Article::getPublishTime, article.getPublishTime())
                    .orderByDesc(Article::getPublishTime)
                    .last("LIMIT 1"));
            Article next = articleMapper.selectOne(Wrappers.<Article>lambdaQuery()
                    .eq(Article::getStatus, 2)
                    .gt(Article::getPublishTime, article.getPublishTime())
                    .orderByAsc(Article::getPublishTime)
                    .last("LIMIT 1"));
            if (prev != null) {
                vo.setPrev(new ArticleDtos.ArticleBrief(prev.getArticleId(), prev.getTitle()));
            }
            if (next != null) {
                vo.setNext(new ArticleDtos.ArticleBrief(next.getArticleId(), next.getTitle()));
            }
        }
        return vo;
    }

    private List<ArticleDtos.ArticleListVO> toVOList(List<Article> articles) {
        if (articles == null || articles.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> categoryIds = articles.stream().map(Article::getCategoryId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> authorIds = articles.stream().map(Article::getAuthorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> categoryNames = categoryIds.isEmpty() ? Collections.emptyMap()
                : categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getCategoryId, Category::getName));
        Map<Long, String> authorNames = authorIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(authorIds).stream()
                .collect(Collectors.toMap(User::getUserId,
                        u -> u.getNickname() == null ? u.getUsername() : u.getNickname()));

        List<Long> articleIds = articles.stream().map(Article::getArticleId).collect(Collectors.toList());
        List<ArticleTag> relations = articleTagMapper.selectList(Wrappers.<ArticleTag>lambdaQuery()
                .in(ArticleTag::getArticleId, articleIds));
        Map<Long, List<Long>> tagIdsByArticle = new HashMap<>();
        for (ArticleTag relation : relations) {
            tagIdsByArticle.computeIfAbsent(relation.getArticleId(), k -> new ArrayList<>())
                    .add(relation.getTagId());
        }
        Set<Long> allTagIds = relations.stream().map(ArticleTag::getTagId).collect(Collectors.toSet());
        Map<Long, String> tagNames = allTagIds.isEmpty() ? Collections.emptyMap()
                : tagMapper.selectBatchIds(allTagIds).stream()
                .collect(Collectors.toMap(Tag::getTagId, Tag::getName));

        List<ArticleDtos.ArticleListVO> list = new ArrayList<>(articles.size());
        for (Article article : articles) {
            ArticleDtos.ArticleListVO vo = new ArticleDtos.ArticleListVO();
            fillBase(vo, article);
            vo.setCategoryName(categoryNames.get(article.getCategoryId()));
            vo.setAuthorName(authorNames.get(article.getAuthorId()));
            List<Long> ids = tagIdsByArticle.getOrDefault(article.getArticleId(), Collections.emptyList());
            vo.setTags(ids.stream().map(tagNames::get).filter(Objects::nonNull).collect(Collectors.toList()));
            list.add(vo);
        }
        return list;
    }

    private void fillBase(ArticleDtos.ArticleListVO vo, Article article) {
        vo.setArticleId(article.getArticleId());
        vo.setTitle(article.getTitle());
        vo.setSummary(article.getSummary());
        vo.setCoverImage(article.getCoverImage());
        vo.setCategoryId(article.getCategoryId());
        vo.setAuthorId(article.getAuthorId());
        vo.setViewCount(article.getViewCount());
        vo.setLikeCount(article.getLikeCount());
        vo.setCommentCount(article.getCommentCount());
        vo.setIsTop(article.getIsTop());
        vo.setStatus(article.getStatus());
        vo.setPublishTime(article.getPublishTime());
        vo.setCreateTime(article.getCreateTime());
    }

    /**
     * 供统计模块复用的浏览量合计。
     */
    public long sumViews() {
        List<Map<String, Object>> maps = articleMapper.selectMaps(Wrappers.<Article>query()
                .select("IFNULL(SUM(view_count), 0) AS total"));
        if (maps.isEmpty() || maps.get(0).get("total") == null) {
            return 0L;
        }
        return ((Number) maps.get(0).get("total")).longValue();
    }

    public long countPublished() {
        Long count = articleMapper.selectCount(Wrappers.<Article>lambdaQuery().eq(Article::getStatus, 2));
        return count == null ? 0 : count;
    }

    public long countAll() {
        Long count = articleMapper.selectCount(Wrappers.<Article>lambdaQuery());
        return count == null ? 0 : count;
    }
}
