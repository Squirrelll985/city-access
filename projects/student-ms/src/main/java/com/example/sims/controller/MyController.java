package com.example.sims.controller;

import com.example.sims.common.Result;
import com.example.sims.entity.Student;
import com.example.sims.entity.SysUser;
import com.example.sims.service.NoticeService;
import com.example.sims.service.ScoreService;
import com.example.sims.service.StudentService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生个人中心接口
 * <p>
 * 当前登录的学生只能查看、修改自己的数据，学生ID 从 Session 中获取，
 * 不接受前端传入，避免通过修改参数越权查看他人信息。
 */
@RestController
@RequestMapping("/api/my")
public class MyController {

    private final StudentService studentService;
    private final ScoreService scoreService;
    private final NoticeService noticeService;

    public MyController(StudentService studentService, ScoreService scoreService, NoticeService noticeService) {
        this.studentService = studentService;
        this.scoreService = scoreService;
        this.noticeService = noticeService;
    }

    /** 获取当前登录学生绑定的学生信息 */
    private Student currentStudent(HttpSession session) {
        SysUser user = (SysUser) session.getAttribute("loginUser");
        if (user.getStudentId() == null) {
            throw new com.example.sims.common.BusinessException("当前账号未绑定学生信息，请联系管理员");
        }
        return studentService.getById(user.getStudentId());
    }

    /** 我的基本信息 */
    @GetMapping("/info")
    public Result<Student> myInfo(HttpSession session) {
        return Result.ok(currentStudent(session));
    }

    /**
     * 修改我的联系方式
     * 只允许修改电话、邮箱、家庭住址，学号、姓名、班级等关键信息由管理员维护
     */
    @PutMapping("/info")
    public Result<Void> updateMyInfo(@RequestBody Student form, HttpSession session) {
        Student student = currentStudent(session);
        student.setPhone(form.getPhone());
        student.setEmail(form.getEmail());
        student.setAddress(form.getAddress());
        student.setStudentNo(student.getStudentNo());
        student.setName(student.getName());
        studentService.update(student);
        return Result.ok("个人信息修改成功", null);
    }

    /** 我的成绩（可按学期筛选） */
    @GetMapping("/scores")
    public Result<List<com.example.sims.entity.Score>> myScores(@RequestParam(required = false) String term,
                                                                HttpSession session) {
        Student student = currentStudent(session);
        return Result.ok(scoreService.myScores(student.getId(), term));
    }

    /** 我的成绩汇总 */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(HttpSession session) {
        Student student = currentStudent(session);
        return Result.ok(scoreService.mySummary(student.getId()));
    }

    /** 学生首页：个人信息 + 成绩汇总 + 最新公告 */
    @GetMapping("/home")
    public Result<Map<String, Object>> home(HttpSession session) {
        Student student = currentStudent(session);
        Map<String, Object> data = new HashMap<>();
        data.put("student", student);
        data.put("summary", scoreService.mySummary(student.getId()));
        data.put("notices", noticeService.latest(5));
        return Result.ok(data);
    }
}
