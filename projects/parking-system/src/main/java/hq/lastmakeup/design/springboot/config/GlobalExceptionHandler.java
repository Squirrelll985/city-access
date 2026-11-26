package hq.lastmakeup.design.springboot.config;

import hq.lastmakeup.design.springboot.util.Result;
import org.apache.shiro.authz.UnauthorizedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

/**
 * 统一异常处理：
 * - 没有权限时后端返回 JSON，前端弹提示
 * - 业务校验异常返回统一 Result
 * - 其他异常进入 error 页面
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UnauthorizedException.class)
    @ResponseBody
    public Result unauthorized() {
        return new Result(403, "没有权限执行该操作", null, null);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    @ResponseBody
    public Result business(Exception e) {
        return Result.error(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView error(Exception e) {
        ModelAndView view = new ModelAndView("error");
        view.addObject("message", e.getMessage() == null ? "系统繁忙，请稍后再试" : e.getMessage());
        return view;
    }
}
