package com.labsafety.qa.op.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.labsafety.qa.auth.entity.SysUser;
import com.labsafety.qa.auth.mapper.SysUserMapper;
import com.labsafety.qa.common.PageResult;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import com.labsafety.qa.op.dto.Dashboard;
import com.labsafety.qa.op.dto.QaRecordVO;
import com.labsafety.qa.op.dto.UserRowVO;
import com.labsafety.qa.op.mapper.OpMapper;
import com.labsafety.qa.rag.service.RagIndexService;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OpService {

    private final DocDocumentMapper documentMapper;
    private final SysUserMapper userMapper;
    private final OpMapper opMapper;
    private final RagIndexService ragIndexService;

    public OpService(DocDocumentMapper documentMapper, SysUserMapper userMapper, OpMapper opMapper,
                     RagIndexService ragIndexService) {
        this.documentMapper = documentMapper;
        this.userMapper = userMapper;
        this.opMapper = opMapper;
        this.ragIndexService = ragIndexService;
    }

    public Dashboard dashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        long docTotal = documentMapper.selectCount(new LambdaQueryWrapper<DocDocument>()
                .ne(DocDocument::getStatus, "DELETED"));
        long docOnline = documentMapper.countByStatus("ONLINE");
        long todayNew = documentMapper.countCreatedSince(todayStart);
        long pending = documentMapper.countByStatus("PENDING");
        long failed = documentMapper.countByStatus("FAILED");
        long userTotal = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRoleCode, "USER"));
        long todayQa = opMapper.countAssistantSince(todayStart);
        long qaTotal = opMapper.countAssistantAll();
        List<Dashboard.TrendPoint> trend = buildTrend(today);
        List<Dashboard.CategoryStat> categoryStats = new ArrayList<>();
        for (Map<String, Object> row : opMapper.selectCategoryStats()) {
            categoryStats.add(new Dashboard.CategoryStat(asString(row, "name"), asLong(row, "cnt")));
        }
        List<Dashboard.RecentQuestion> recent = new ArrayList<>();
        for (Map<String, Object> row : opMapper.selectRecentQuestions()) {
            recent.add(new Dashboard.RecentQuestion(asString(row, "nickname"), asString(row, "question"),
                    asDateTime(row, "created_at")));
        }
        return new Dashboard(docTotal, docOnline, todayNew, todayQa, pending, failed, userTotal, qaTotal,
                ragIndexService.vectorCount(), trend, categoryStats, recent);
    }

    public PageResult<QaRecordVO> qaPage(long page, long size, String start, String end, String keyword) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        LocalDateTime startTime = parseStart(start);
        LocalDateTime endTime = parseEnd(end);
        Page<QaRecordVO> result = new Page<>(safePage, safeSize);
        opMapper.selectQaPage(result, startTime, endTime, keyword == null ? null : keyword.trim());
        return PageResult.of(result.getRecords(), result.getTotal(), safePage, safeSize);
    }

    public PageResult<UserRowVO> userPage(long page, long size, String keyword) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(100, Math.max(1, size));
        Page<UserRowVO> result = new Page<>(safePage, safeSize);
        opMapper.selectUserPage(result, keyword == null ? null : keyword.trim());
        return PageResult.of(result.getRecords(), result.getTotal(), safePage, safeSize);
    }

    private List<Dashboard.TrendPoint> buildTrend(LocalDate today) {
        LocalDateTime start = today.minusDays(6).atStartOfDay();
        Map<String, Long> values = new HashMap<>();
        for (Map<String, Object> row : opMapper.selectDailyQa(start)) {
            Object day = value(row, "qa_day");
            String key;
            if (day instanceof Date date) {
                key = date.toLocalDate().toString();
            } else if (day instanceof LocalDate localDate) {
                key = localDate.toString();
            } else {
                key = String.valueOf(day).substring(0, 10);
            }
            values.put(key, asLong(row, "cnt"));
        }
        List<Dashboard.TrendPoint> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            trend.add(new Dashboard.TrendPoint(date.format(DateTimeFormatter.ofPattern("MM-dd")),
                    values.getOrDefault(date.toString(), 0L)));
        }
        return trend;
    }

    private LocalDateTime parseStart(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        if (text.length() == 10) {
            return LocalDate.parse(text).atStartOfDay();
        }
        return LocalDateTime.parse(text.replace(" ", "T"));
    }

    private LocalDateTime parseEnd(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        if (text.length() == 10) {
            return LocalDate.parse(text).atTime(LocalTime.MAX);
        }
        return LocalDateTime.parse(text.replace(" ", "T"));
    }

    private Object value(Map<String, Object> row, String key) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private String asString(Map<String, Object> row, String key) {
        Object value = value(row, key);
        if (value == null) {
            return "";
        }
        if (value instanceof java.sql.Clob clob) {
            try {
                long length = clob.length();
                return clob.getSubString(1, (int) Math.min(length, 2000));
            } catch (java.sql.SQLException ex) {
                return "";
            }
        }
        return String.valueOf(value);
    }

    private long asLong(Map<String, Object> row, String key) {
        Object value = value(row, key);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value == null ? 0 : Long.parseLong(String.valueOf(value));
    }

    private LocalDateTime asDateTime(Map<String, Object> row, String key) {
        Object value = value(row, key);
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return null;
    }
}
