package hq.lastmakeup.design.springboot.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.SysLog;
import hq.lastmakeup.design.springboot.mapper.LogMapper;
import hq.lastmakeup.design.springboot.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 日志业务实现。
 */
@Service
public class LogServiceImpl implements LogService {

    @Autowired
    private LogMapper logMapper;

    @Override
    public void save(SysLog log) {
        logMapper.insert(log);
    }

    @Override
    public PageInfo<SysLog> page(String keyword, String logType, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(logMapper.search(keyword, logType));
    }
}
