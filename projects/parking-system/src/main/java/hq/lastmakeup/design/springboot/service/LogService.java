package hq.lastmakeup.design.springboot.service;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.SysLog;

/**
 * 日志业务接口。
 */
public interface LogService {

    void save(SysLog log);

    PageInfo<SysLog> page(String keyword, String logType, int pageNum, int pageSize);
}
