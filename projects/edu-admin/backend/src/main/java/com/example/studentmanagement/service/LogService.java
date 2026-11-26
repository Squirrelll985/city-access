package com.example.studentmanagement.service;

import com.example.studentmanagement.common.PageResult;
import com.example.studentmanagement.dto.LogQuery;
import com.example.studentmanagement.entity.OperationLog;
import com.example.studentmanagement.mapper.OperationLogMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LogService {

    private final OperationLogMapper logMapper;

    public LogService(OperationLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    public PageResult<OperationLog> page(LogQuery query) {
        query.normalize();
        long total = logMapper.count(query);
        List<OperationLog> records = total == 0 ? List.of() : logMapper.search(query);
        return PageResult.of(records, total, query.getPage(), query.getSize());
    }

    public List<String> modules() {
        return logMapper.findModules();
    }

    public void clear() {
        logMapper.deleteAll();
    }

    public void delete(Long id) {
        logMapper.deleteById(id);
    }
}
