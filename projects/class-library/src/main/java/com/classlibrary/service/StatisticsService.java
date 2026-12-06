package com.classlibrary.service;

import com.classlibrary.dao.StatisticsDao;
import com.classlibrary.model.RankItem;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * 统计分析业务逻辑层
 */
public class StatisticsService {

    private final StatisticsDao statisticsDao = new StatisticsDao();

    public List<RankItem> getTopBooks() throws SQLException {
        return statisticsDao.getTopBooks();
    }

    public List<RankItem> getTopStudents() throws SQLException {
        return statisticsDao.getTopStudents();
    }

    public Map<String, Integer> getStatusCounts() throws SQLException {
        return statisticsDao.getStatusCounts();
    }

    /**
     * 获取指定状态的借阅数量
     */
    public int getCountByStatus(Map<String, Integer> statusCounts, String status) {
        return statusCounts.getOrDefault(status, 0);
    }
}
