package com.blog.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.blog.entity.Article;
import com.blog.entity.ArticleTag;
import com.blog.entity.Category;
import com.blog.entity.Comment;
import com.blog.entity.Tag;
import com.blog.entity.User;
import com.blog.entity.VisitLog;
import com.blog.mapper.ArticleMapper;
import com.blog.mapper.ArticleTagMapper;
import com.blog.mapper.CategoryMapper;
import com.blog.mapper.CommentMapper;
import com.blog.mapper.TagMapper;
import com.blog.mapper.UserMapper;
import com.blog.mapper.VisitLogMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 首次启动时初始化演示数据：管理员、分类、标签、文章、评论与访问日志。
 * 数据库已有用户数据时自动跳过，保证可重复启动。
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final TagMapper tagMapper;
    private final ArticleMapper articleMapper;
    private final ArticleTagMapper articleTagMapper;
    private final CommentMapper commentMapper;
    private final VisitLogMapper visitLogMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) {
        Long users = userMapper.selectCount(Wrappers.<User>lambdaQuery());
        if (users != null && users > 0) {
            log.info("检测到已有数据，跳过演示数据初始化");
            return;
        }
        log.info("开始初始化演示数据……");

        User admin = createUser("admin", "admin123", "管理员", "admin@blog.local", 2);
        User demo = createUser("demo", "123456", "张三", "demo@blog.local", 1);
        createUser("alice", "123456", "李四", "alice@blog.local", 1);

        Map<String, Category> categories = new HashMap<>();
        categories.put("backend", createCategory("后端开发", "Java、Spring 与接口设计", 1));
        categories.put("frontend", createCategory("前端开发", "Vue、工程化与交互实现", 2));
        categories.put("database", createCategory("数据库", "MySQL、Redis 与数据建模", 3));
        categories.put("devops", createCategory("运维部署", "Nginx、部署与性能优化", 4));
        categories.put("reading", createCategory("读书笔记", "技术书籍与学习方法", 5));

        Map<String, Tag> tags = new HashMap<>();
        String[] tagNames = {"Spring Boot", "Java", "Vue", "MySQL", "Redis", "JWT", "缓存", "架构"};
        for (String name : tagNames) {
            Tag tag = new Tag();
            tag.setName(name);
            tagMapper.insert(tag);
            tags.put(name, tag);
        }

        List<Article> articles = seedArticles(admin, categories, tags);
        seedComments(articles, demo, admin);
        seedVisits(articles);

        log.info("演示数据初始化完成：用户 3 个，分类 {} 个，标签 {} 个，文章 {} 篇",
                categories.size(), tags.size(), articles.size());
    }

    private User createUser(String username, String password, String nickname, String email, int role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        return user;
    }

    private Category createCategory(String name, String description, int sort) {
        Category category = new Category();
        category.setName(name);
        category.setDescription(description);
        category.setSort(sort);
        categoryMapper.insert(category);
        return category;
    }

    private List<Article> seedArticles(User admin, Map<String, Category> categories, Map<String, Tag> tags) {
        List<Article> list = new ArrayList<>();
        list.add(article("从零搭建 Spring Boot 博客系统：项目结构设计",
                "记录项目从建包到分层的完整过程，说明 controller、service、mapper 三层职责与依赖注入的写法。",
                categories.get("backend"), admin, 1, 1, 328,
                "<p>一个可持续维护的 Spring Boot 项目，第一步不是写接口，而是把包结构定下来。本文记录个人博客系统后端的搭建过程。</p>"
                        + "<h2>一、包结构划分</h2>"
                        + "<p>项目按职责划分为 controller、service、mapper、entity、dto、config、common 七个包。controller 只负责参数接收与结果封装，业务规则集中在 service，数据访问交给 mapper。这样的划分让每一层的测试都可以独立完成。</p>"
                        + "<h2>二、统一响应结构</h2>"
                        + "<p>所有接口返回 <code>{code, message, data, timestamp}</code>，前端只需在拦截器里判断 code 是否为 200，避免为每个接口单独写错误处理。</p>"
                        + "<h2>三、配置外部化</h2>"
                        + "<p>数据库、JWT 密钥、上传目录全部写入 application.yml，并使用环境变量覆盖，方便在开发机与服务器之间切换。</p>",
                "Spring Boot", "Java"));
        list.add(article("JWT 无状态认证：签发、校验与黑名单设计",
                "从令牌结构讲到过滤器实现，并给出 Redis 黑名单解决退出登录的具体做法。",
                categories.get("backend"), admin, 3, 1, 256,
                "<p>前后端分离之后，服务端不再保存会话，认证信息需要随每次请求携带，JWT 是最常见的方案。</p>"
                        + "<h2>一、令牌结构</h2>"
                        + "<p>JWT 由头部、载荷与签名三部分组成。载荷中放入用户标识、角色与过期时间，服务端用 HS256 对前两部分签名，任何篡改都会导致校验失败。</p>"
                        + "<h2>二、过滤器校验</h2>"
                        + "<p>自定义过滤器继承 <code>OncePerRequestFilter</code>，在请求进入控制器前解析 Authorization 头，把认证信息写入 SecurityContext。</p>"
                        + "<h2>三、退出登录</h2>"
                        + "<p>令牌一经签发便无法撤销，因此退出时把令牌摘要写入 Redis 并设置与剩余有效期一致的过期时间，后续请求命中黑名单即被拒绝。</p>",
                "JWT", "Spring Boot"));
        list.add(article("Redis 缓存的三大经典问题：穿透、击穿与雪崩",
                "分别说明三种缓存失效场景的成因，并给出布隆过滤器、互斥锁与随机过期时间的应对方案。",
                categories.get("database"), admin, 5, 1, 412,
                "<p>把热点数据放进缓存能显著降低数据库压力，但缓存失效的瞬间往往才是系统最脆弱的时刻。</p>"
                        + "<h2>一、缓存穿透</h2>"
                        + "<p>查询一个数据库里也不存在的键，请求会绕过缓存直接打到数据库。常见做法是缓存空值或使用布隆过滤器提前拦截。</p>"
                        + "<h2>二、缓存击穿</h2>"
                        + "<p>某个热点键过期时大量请求同时涌入，可用互斥锁保证只有一个请求回源。</p>"
                        + "<h2>三、缓存雪崩</h2>"
                        + "<p>大量键在同一时刻失效，解决方式是在基础过期时间上叠加随机值。本博客的文章详情缓存设置为 30 分钟并叠加 0 至 300 秒随机值。</p>",
                "Redis", "缓存"));
        list.add(article("Vue 3 组合式 API 上手笔记",
                "对比选项式与组合式两种写法，总结 setup 语法糖下状态、计算属性与生命周期的使用方式。",
                categories.get("frontend"), admin, 8, 0, 198,
                "<p>组合式 API 最大的价值是把同一业务逻辑的代码收拢到一起，而不是散落在 data、computed 与 methods 中。</p>"
                        + "<h2>一、响应式基础</h2>"
                        + "<p><code>ref</code> 用于基本类型，<code>reactive</code> 用于对象；解构 reactive 对象会丢失响应性，需要配合 <code>toRefs</code>。</p>"
                        + "<h2>二、逻辑复用</h2>"
                        + "<p>把分页、请求加载状态抽成组合式函数，多个页面可以直接复用，测试也更方便。</p>",
                "Vue"));
        list.add(article("MyBatis-Plus 分页与逻辑删除的正确用法",
                "结合博客文章表，演示分页插件、逻辑删除与自动填充时间字段的配置方式。",
                categories.get("backend"), admin, 12, 0, 175,
                "<p>MyBatis-Plus 在 MyBatis 之上补齐了单表 CRUD 的样板代码，但分页与逻辑删除仍需正确配置才能生效。</p>"
                        + "<h2>一、分页插件</h2>"
                        + "<p>注册 <code>PaginationInnerInterceptor</code> 后，传入 Page 对象即可自动改写 SQL 并返回总数。</p>"
                        + "<h2>二、逻辑删除</h2>"
                        + "<p>在实体字段上标注 <code>@TableLogic</code>，删除操作会变成更新 is_deleted 字段，查询时自动追加过滤条件。</p>",
                "Java", "Spring Boot"));
        list.add(article("MySQL 索引设计：联合索引与最左前缀",
                "以文章列表查询为例，说明联合索引的字段顺序如何影响执行计划。",
                categories.get("database"), admin, 18, 0, 366,
                "<p>列表页最常见的查询是“已发布 + 按发布时间倒序”，把这两个条件做成联合索引，可以让排序也走索引。</p>"
                        + "<h2>一、最左前缀</h2>"
                        + "<p>联合索引 (status, publish_time) 可以支撑 status 的等值查询与 publish_time 的排序，但单独按 publish_time 查询无法使用该索引。</p>"
                        + "<h2>二、覆盖索引</h2>"
                        + "<p>把列表页需要的字段放进索引，可以避免回表，进一步降低 IO。</p>",
                "MySQL"));
        list.add(article("富文本 XSS 防护：Jsoup 白名单过滤实战",
                "说明为什么不能只在前端过滤，以及服务端白名单清洗的具体实现。",
                categories.get("backend"), admin, 25, 0, 143,
                "<p>富文本必须保留 HTML，因此不能简单转义，只能按白名单清洗。</p>"
                        + "<h2>一、白名单策略</h2>"
                        + "<p>只允许 p、h1-h4、ul、li、pre、code、img、a 等标签，以及 href、src、alt 等属性，script、iframe 与 on 开头的事件属性一律移除。</p>"
                        + "<h2>二、入库前清洗</h2>"
                        + "<p>清洗放在服务端入库之前完成，展示时直接输出，避免多处渲染逻辑不一致带来的漏洞。</p>",
                "Java", "架构"));
        list.add(article("Element Plus 表格与表单的常见坑",
                "整理后台管理页面中表格列宽、表单校验与弹窗复用的几个实践要点。",
                categories.get("frontend"), admin, 34, 0, 121,
                "<p>后台页面大量使用表格与表单，以下三个问题最容易踩坑。</p>"
                        + "<ul><li>表格列宽需要设置 min-width，否则内容过长会挤压其他列；</li>"
                        + "<li>表单校验规则要在关闭弹窗时重置，避免上一次的错误提示残留；</li>"
                        + "<li>分页参数与筛选条件要联动，切换筛选后页码必须重置为 1。</li></ul>",
                "Vue"));
        list.add(article("Nginx 反向代理与前后端分离部署",
                "给出一次完整的上线过程：打包、上传、Nginx 配置与常见 404 排查。",
                categories.get("devops"), admin, 45, 0, 287,
                "<p>前后端分离项目上线时，通常由 Nginx 同时承担静态资源分发与接口反向代理。</p>"
                        + "<h2>一、构建与上传</h2>"
                        + "<p>前端执行 <code>npm run build</code> 生成 dist，后端用 Maven 打包成可执行 jar，统一上传到服务器。</p>"
                        + "<h2>二、代理配置</h2>"
                        + "<pre><code>location /api/ { proxy_pass http://127.0.0.1:8080/api/; }\nlocation / { try_files $uri $uri/ /index.html; }</code></pre>"
                        + "<p>第二行是单页应用的关键，否则刷新子路由会返回 404。</p>",
                "架构"));
        list.add(article("评论系统设计：审核、敏感词与限流",
                "介绍评论从提交到展示的完整链路，以及审核状态机与防刷策略。",
                categories.get("backend"), admin, 60, 0, 209,
                "<p>评论是最容易被滥用的功能，设计时需要在互动性与可控性之间取平衡。</p>"
                        + "<h2>一、审核状态机</h2>"
                        + "<p>评论提交后状态为待审核，管理员通过后才会在前台展示，拒绝的评论保留记录便于追溯。</p>"
                        + "<h2>二、防刷与敏感词</h2>"
                        + "<p>同一用户在 60 秒内最多提交 3 条评论，超出即拒绝；内容经过 DFA 敏感词过滤器检测，命中直接返回提示。</p>",
                "Java", "架构"));
        list.add(article("《代码整洁之道》读书笔记",
                "记录命名、函数长度与注释三个方面的阅读收获，以及在自己项目中的落地。",
                categories.get("reading"), admin, 75, 0, 96,
                "<p>这本书最有价值的地方不是规则本身，而是让“可读性”成为写代码时的第一优先级。</p>"
                        + "<h2>一、命名</h2>"
                        + "<p>变量名应当说明它是什么，而不是它怎么来的。避免 data、list、temp 这类无信息量的名字。</p>"
                        + "<h2>二、函数</h2>"
                        + "<p>函数应当只做一件事，参数尽量不超过三个。长函数往往意味着隐藏了多个职责。</p>",
                "架构"));
        list.add(article("2026 年个人博客重构复盘",
                "从 WordPress 迁移到自建系统的原因、过程与效果对比。",
                categories.get("devops"), admin, 90, 0, 158,
                "<p>旧站基于 WordPress，插件繁多、加载缓慢，决定用 Spring Boot 与 Vue 重写。</p>"
                        + "<h2>一、迁移方案</h2>"
                        + "<p>文章数据从 WordPress 导出为 XML，编写脚本清洗后导入新库，图片统一迁移到对象存储。</p>"
                        + "<h2>二、效果</h2>"
                        + "<p>首页首屏从 3.2 秒降到 0.9 秒，后台发布流程从五步简化为两步。</p>",
                "架构"));
        // 草稿与已下架文章，用于演示后台状态管理
        list.add(article("（草稿）Spring Security 方法级权限实践",
                "尚未完成的草稿，用于演示后台草稿状态。",
                categories.get("backend"), admin, 0, 0, 0,
                "<p>本文尚未完成，计划介绍 @PreAuthorize 与自定义权限表达式的用法。</p>", 0, "Java"));
        list.add(article("（已下架）旧版博客迁移说明",
                "已下架的历史文章。",
                categories.get("devops"), admin, 120, 0, 32,
                "<p>该文章已下架，仅保留记录。</p>", 3, "架构"));
        return list;
    }

    private Article article(String title, String summary, Category category, User author, int daysAgo,
                            int isTop, int views, String content, Integer status, String... tagNames) {
        Article article = new Article();
        article.setTitle(title);
        article.setSummary(summary);
        article.setContent(content);
        article.setCategoryId(category.getCategoryId());
        article.setAuthorId(author.getUserId());
        article.setStatus(status);
        article.setIsTop(isTop);
        article.setViewCount(views);
        article.setLikeCount(Math.max(1, views / 20));
        article.setCommentCount(0);
        article.setPublishTime(LocalDateTime.now().minusDays(daysAgo).withHour(9).withMinute(30).withSecond(0));
        articleMapper.insert(article);

        List<String> names = Arrays.asList(tagNames);
        for (String name : names) {
            Tag tag = tagMapper.selectOne(Wrappers.<Tag>lambdaQuery().eq(Tag::getName, name));
            if (tag != null) {
                articleTagMapper.insertOne(article.getArticleId(), tag.getTagId());
            }
        }
        return article;
    }

    private Article article(String title, String summary, Category category, User author, int daysAgo,
                            int isTop, int views, String content, String... tagNames) {
        return article(title, summary, category, author, daysAgo, isTop, views, content, 2, tagNames);
    }

    private void seedComments(List<Article> articles, User demo, User admin) {
        List<Article> published = new ArrayList<>();
        for (Article article : articles) {
            if (article.getStatus() == 2) {
                published.add(article);
            }
        }
        if (published.isEmpty()) {
            return;
        }
        Article first = published.get(0);
        Article second = published.get(1);
        Article third = published.get(2);

        Comment c1 = comment(first.getArticleId(), demo.getUserId(), 0L, "结构划分讲得很清楚，正好在重构项目，谢谢分享。", 1, 6);
        Comment c2 = comment(first.getArticleId(), admin.getUserId(), c1.getCommentId(), "感谢支持，配置文件部分我后面再补一篇。", 1, 5);
        comment(first.getArticleId(), demo.getUserId(), 0L, "请问统一响应结构里的 timestamp 用的是什么格式？", 1, 3);
        comment(second.getArticleId(), demo.getUserId(), 0L, "黑名单方案很实用，之前一直被退出登录困扰。", 1, 4);
        comment(second.getArticleId(), admin.getUserId(), 0L, "如果集群部署，密钥一定要统一配置。", 1, 2);
        comment(third.getArticleId(), demo.getUserId(), 0L, "随机过期时间这个细节很关键，学到了。", 1, 1);
        comment(third.getArticleId(), demo.getUserId(), 0L, "加微信送资料，有需要的私聊", 0, 0);
        comment(first.getArticleId(), demo.getUserId(), 0L, "期待下一篇讲一下统一异常处理。", 0, 0);

        // 修正文章评论数
        List<Comment> approved = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getStatus, 1));
        Map<Long, Integer> counts = new HashMap<>();
        for (Comment comment : approved) {
            counts.merge(comment.getArticleId(), 1, Integer::sum);
        }
        for (Article article : published) {
            Integer count = counts.get(article.getArticleId());
            if (count != null) {
                articleMapper.update(null, Wrappers.<Article>lambdaUpdate()
                        .eq(Article::getArticleId, article.getArticleId())
                        .set(Article::getCommentCount, count));
            }
        }
    }

    private Comment comment(Long articleId, Long userId, Long parentId, String content, int status, int daysAgo) {
        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setContent(content);
        comment.setStatus(status);
        comment.setIp("127.0.0." + (10 + status));
        commentMapper.insert(comment);
        commentMapper.update(null, Wrappers.<Comment>lambdaUpdate()
                .eq(Comment::getCommentId, comment.getCommentId())
                .set(Comment::getCreateTime, LocalDateTime.now().minusDays(daysAgo)));
        return comment;
    }

    private void seedVisits(List<Article> articles) {
        Random random = new Random(20261025L);
        List<Long> ids = new ArrayList<>();
        for (Article article : articles) {
            if (article.getStatus() == 2) {
                ids.add(article.getArticleId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        for (int day = 6; day >= 0; day--) {
            LocalDate date = LocalDate.now().minusDays(day);
            int visits = 30 + random.nextInt(40) + (6 - day) * 3;
            for (int i = 0; i < visits; i++) {
                VisitLog visit = new VisitLog();
                visit.setArticleId(ids.get(random.nextInt(ids.size())));
                visit.setIp("192.168." + (1 + random.nextInt(3)) + "." + (1 + random.nextInt(120)));
                visit.setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120.0");
                visit.setReferer("https://www.google.com/");
                visit.setVisitTime(date.atTime(random.nextInt(23), random.nextInt(60)));
                visitLogMapper.insert(visit);
            }
        }
    }
}
