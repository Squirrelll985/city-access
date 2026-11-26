package hq.lastmakeup.design.springboot.controller;

import hq.lastmakeup.design.springboot.annotation.Log;
import hq.lastmakeup.design.springboot.entity.User;
import hq.lastmakeup.design.springboot.service.UserService;
import hq.lastmakeup.design.springboot.util.CaptchaUtil;
import hq.lastmakeup.design.springboot.util.Result;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.AuthenticationException;
import org.apache.shiro.authc.LockedAccountException;
import org.apache.shiro.authc.UnknownAccountException;
import org.apache.shiro.authc.UsernamePasswordToken;
import org.apache.shiro.subject.Subject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录、注册、验证码。
 * 登录和注册全部由前端 Ajax 提交，后端返回 JSON。
 */
@Controller
public class LoginController {

    @Autowired
    private UserService userService;

    @GetMapping("/login")
    public String loginPage() {
        if (SecurityUtils.getSubject().isAuthenticated()) {
            return "redirect:/index";
        }
        return "login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    /**
     * 生成验证码图片，验证码文本保存在 Session 中。
     */
    @GetMapping("/captcha")
    public void captcha(HttpServletResponse response, HttpSession session) throws IOException {
        CaptchaUtil.write(response, session);
    }

    @PostMapping("/doLogin")
    @ResponseBody
    @Log(module = "认证", operation = "登录系统")
    public Result doLogin(@RequestParam String username,
                          @RequestParam String password,
                          @RequestParam String captcha,
                          HttpSession session) {
        String code = (String) session.getAttribute("captcha");
        if (code == null || captcha == null || !code.equalsIgnoreCase(captcha.trim())) {
            session.removeAttribute("captcha");
            return Result.error("验证码错误，请重新输入");
        }

        try {
            Subject subject = SecurityUtils.getSubject();
            if (subject.isAuthenticated()) {
                subject.logout();
            }
            subject.login(new UsernamePasswordToken(username.trim(), password));
            User user = userService.findByUsername(username.trim());
            // 页面右上角显示当前用户，使用 Servlet Session 方便 Thymeleaf 读取
            session.setAttribute("loginUser", user);
            session.removeAttribute("captcha");
            return Result.ok("登录成功", "/index");
        } catch (UnknownAccountException e) {
            session.removeAttribute("captcha");
            return Result.error("用户名不存在");
        } catch (LockedAccountException e) {
            session.removeAttribute("captcha");
            return Result.error("账号已被禁用");
        } catch (AuthenticationException e) {
            session.removeAttribute("captcha");
            return Result.error("用户名或密码错误");
        }
    }

    @PostMapping("/doRegister")
    @ResponseBody
    @Log(module = "认证", operation = "注册账号")
    public Result doRegister(@RequestParam String username,
                             @RequestParam String password,
                             @RequestParam String confirmPassword,
                             @RequestParam(required = false) String realName) {
        if (!password.equals(confirmPassword)) {
            return Result.error("两次输入的密码不一致");
        }
        try {
            userService.register(username, password, realName);
            return Result.ok("注册成功，请登录");
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }
}
