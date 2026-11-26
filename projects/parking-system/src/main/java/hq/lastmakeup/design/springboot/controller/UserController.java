package hq.lastmakeup.design.springboot.controller;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.annotation.Log;
import hq.lastmakeup.design.springboot.entity.User;
import hq.lastmakeup.design.springboot.service.UserService;
import hq.lastmakeup.design.springboot.util.Result;
import hq.lastmakeup.design.springboot.util.WebUtil;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 用户管理，仅管理员可访问。
 */
@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/list")
    @RequiresPermissions("admin")
    public String list(@RequestParam(defaultValue = "1") Integer pageNum, Model model) {
        PageInfo<User> pageInfo = userService.page(WebUtil.pageNum(pageNum), 8);
        model.addAttribute("pageInfo", pageInfo);
        return "user/list";
    }

    @PostMapping("/status")
    @ResponseBody
    @RequiresPermissions("admin")
    @Log(module = "用户管理", operation = "修改用户状态")
    public Result status(@RequestParam Long userId, @RequestParam Integer status) {
        userService.updateStatus(userId, status);
        return Result.ok(status == 1 ? "已启用" : "已禁用");
    }
}
