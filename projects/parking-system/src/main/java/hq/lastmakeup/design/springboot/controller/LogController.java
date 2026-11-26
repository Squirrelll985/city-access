package hq.lastmakeup.design.springboot.controller;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.SysLog;
import hq.lastmakeup.design.springboot.service.LogService;
import hq.lastmakeup.design.springboot.util.WebUtil;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 访问/操作日志查询，仅管理员可访问。
 */
@Controller
@RequestMapping("/log")
public class LogController {

    @Autowired
    private LogService logService;

    @GetMapping("/list")
    @RequiresPermissions("admin")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String logType,
                       @RequestParam(defaultValue = "1") Integer pageNum,
                       Model model) {
        PageInfo<SysLog> pageInfo = logService.page(keyword, logType, WebUtil.pageNum(pageNum), 10);
        model.addAttribute("pageInfo", pageInfo);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("logType", logType == null ? "" : logType);
        return "log/list";
    }
}
