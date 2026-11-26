package com.readingnotes.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;

/**
 * 便于答辩演示：访问根路径或 /demo/ 时进入配套 Web 演示页。
 * 鸿蒙端才是课程提交的前端主体，此页面仅用于投屏演示与接口自测。
 */
@Controller
public class DemoController {

    @GetMapping({"/", "/demo", "/demo/"})
    public void demo(HttpServletResponse response) throws IOException {
        response.sendRedirect("/demo/index.html");
    }
}
