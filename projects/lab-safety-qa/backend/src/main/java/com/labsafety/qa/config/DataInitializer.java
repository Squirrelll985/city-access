package com.labsafety.qa.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.labsafety.qa.auth.entity.SysUser;
import com.labsafety.qa.auth.mapper.SysUserMapper;
import com.labsafety.qa.category.entity.DocCategory;
import com.labsafety.qa.category.mapper.DocCategoryMapper;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final AppProperties properties;
    private final SysUserMapper userMapper;
    private final DocCategoryMapper categoryMapper;
    private final DocDocumentMapper documentMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AppProperties properties, SysUserMapper userMapper, DocCategoryMapper categoryMapper,
                           DocDocumentMapper documentMapper, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userMapper = userMapper;
        this.categoryMapper = categoryMapper;
        this.documentMapper = documentMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (!properties.getSeed().isEnabled()) {
            return;
        }
        Long adminId = ensureUser("admin", System.getenv("DEMO_ACCOUNT_PASSWORD"), "实验室管理员", "ADMIN", "/avatars/admin.svg");
        ensureUser("student", "Lab@1234", "李同学", "USER", "/avatars/student.svg");
        Map<String, DocCategory> categories = ensureCategories();
        long docCount = documentMapper.selectCount(null);
        if (docCount == 0) {
            seedDocuments(categories, adminId);
        }
        log.info("Demo data ready: categories={}, documents={}", categories.size(), documentMapper.selectCount(null));
    }

    private Long ensureUser(String username, String password, String nickname, String role, String avatar) {
        SysUser existing = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (existing != null) {
            return existing.getId();
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setRoleCode(role);
        user.setAvatar(avatar);
        user.setStatus("ACTIVE");
        user.setFailedAttempts(0);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);
        return user.getId();
    }

    private Map<String, DocCategory> ensureCategories() {
        List<CategorySeed> seeds = List.of(
                new CategorySeed("regulation", "安全管理制度", "shield", "/covers/regulation.svg", 1),
                new CategorySeed("chemicals", "危险化学品", "flask", "/covers/chemicals.svg", 2),
                new CategorySeed("equipment", "仪器设备操作", "microscope", "/covers/equipment.svg", 3),
                new CategorySeed("emergency", "应急处置", "alert", "/covers/emergency.svg", 4),
                new CategorySeed("training", "安全培训考核", "book", "/covers/training.svg", 5)
        );
        Map<String, DocCategory> result = new LinkedHashMap<>();
        for (CategorySeed seed : seeds) {
            DocCategory category = categoryMapper.selectOne(new LambdaQueryWrapper<DocCategory>()
                    .eq(DocCategory::getCode, seed.code()));
            if (category == null) {
                category = new DocCategory();
                category.setParentId(0L);
                category.setName(seed.name());
                category.setCode(seed.code());
                category.setIcon(seed.icon());
                category.setCoverUrl(seed.cover());
                category.setSortNo(seed.sort());
                category.setEnabled(1);
                category.setCreatedAt(LocalDateTime.now());
                category.setUpdatedAt(LocalDateTime.now());
                categoryMapper.insert(category);
            }
            result.put(seed.code(), category);
        }
        return result;
    }

    private void seedDocuments(Map<String, DocCategory> categories, Long adminId) throws Exception {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:seed/*.md");
        List<Resource> ordered = new ArrayList<>(List.of(resources));
        ordered.sort(Comparator.comparing(resource -> resource.getFilename() == null ? "" : resource.getFilename()));
        for (Resource resource : ordered) {
            String text;
            try (InputStream inputStream = resource.getInputStream()) {
                text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
            SeedDocument seed = parse(text, resource.getFilename());
            DocCategory category = categories.get(seed.category());
            if (category == null) {
                log.warn("Unknown category {} in {}", seed.category(), resource.getFilename());
                continue;
            }
            DocDocument document = new DocDocument();
            document.setCategoryId(category.getId());
            document.setTitle(seed.title());
            document.setSummary(seed.summary());
            document.setContentText(seed.content());
            document.setCoverUrl(category.getCoverUrl());
            document.setStatus("PENDING");
            document.setViewCount(0);
            document.setCreatedBy(adminId);
            document.setCreatedAt(LocalDateTime.now());
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.insert(document);
        }
    }

    private SeedDocument parse(String text, String filename) {
        Map<String, String> header = new HashMap<>();
        String content = text;
        if (text.startsWith("---")) {
            int end = text.indexOf("\n---", 3);
            if (end > 0) {
                String head = text.substring(3, end).trim();
                for (String line : head.split("\\n")) {
                    int colon = line.indexOf(':');
                    if (colon > 0) {
                        header.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
                    }
                }
                content = text.substring(end + 4).trim();
            }
        }
        String title = header.getOrDefault("title", filename == null ? "未命名文档" : filename);
        String summary = header.getOrDefault("summary", "");
        return new SeedDocument(header.getOrDefault("category", "regulation"), title, summary, content);
    }

    private record CategorySeed(String code, String name, String icon, String cover, int sort) {
    }

    private record SeedDocument(String category, String title, String summary, String content) {
    }
}
