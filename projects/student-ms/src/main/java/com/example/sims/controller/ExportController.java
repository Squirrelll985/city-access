package com.example.sims.controller;

import com.example.sims.entity.Score;
import com.example.sims.entity.Student;
import com.example.sims.mapper.ScoreMapper;
import com.example.sims.mapper.StudentMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 数据导出接口（仅管理员）
 * <p>
 * 使用 CSV 格式导出，Excel 可以直接打开；文件头写入 UTF-8 BOM，避免中文乱码。
 */
@RestController
@RequestMapping("/api/admin/export")
public class ExportController {

    private final StudentMapper studentMapper;
    private final ScoreMapper scoreMapper;

    public ExportController(StudentMapper studentMapper, ScoreMapper scoreMapper) {
        this.studentMapper = studentMapper;
        this.scoreMapper = scoreMapper;
    }

    /** 导出学生信息 */
    @GetMapping("/students")
    public void exportStudents(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Integer classId,
                               @RequestParam(required = false) String gender,
                               @RequestParam(required = false) Integer status,
                               HttpServletResponse response) throws Exception {
        List<Student> list = studentMapper.search(keyword, classId, gender, status, 0, 10000);
        prepareResponse(response, "学生信息表");
        try (PrintWriter writer = response.getWriter()) {
            writer.write('\ufeff');
            writer.println("学号,姓名,性别,出生日期,班级,联系电话,电子邮箱,家庭住址,入学日期,学籍状态");
            for (Student s : list) {
                writer.println(String.join(",",
                        csv(s.getStudentNo()), csv(s.getName()), csv(s.getGender()),
                        csv(s.getBirthday() == null ? "" : s.getBirthday().toString()),
                        csv(s.getClassName()), csv(s.getPhone()), csv(s.getEmail()),
                        csv(s.getAddress()),
                        csv(s.getEnrollDate() == null ? "" : s.getEnrollDate().toString()),
                        csv(statusText(s.getStatus()))));
            }
        }
    }

    /** 导出成绩信息 */
    @GetMapping("/scores")
    public void exportScores(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) Integer classId,
                             @RequestParam(required = false) Integer courseId,
                             @RequestParam(required = false) String term,
                             HttpServletResponse response) throws Exception {
        List<Score> list = scoreMapper.search(keyword, classId, courseId, term, 0, 10000);
        prepareResponse(response, "学生成绩表");
        try (PrintWriter writer = response.getWriter()) {
            writer.write('\ufeff');
            writer.println("学号,姓名,班级,课程编号,课程名称,学分,任课教师,学期,成绩,考试日期,备注");
            for (Score s : list) {
                writer.println(String.join(",",
                        csv(s.getStudentNo()), csv(s.getStudentName()), csv(s.getClassName()),
                        csv(s.getCourseNo()), csv(s.getCourseName()),
                        csv(s.getCredit() == null ? "" : s.getCredit().toPlainString()),
                        csv(s.getTeacher()), csv(s.getTerm()),
                        csv(s.getScore() == null ? "" : s.getScore().toPlainString()),
                        csv(s.getExamTime() == null ? "" : s.getExamTime().toString()),
                        csv(s.getRemark())));
            }
        }
    }

    /** 设置下载响应头 */
    private void prepareResponse(HttpServletResponse response, String fileName) throws Exception {
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String encoded = URLEncoder.encode(fileName + ".csv", StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
    }

    /** CSV 字段转义：包含逗号、引号或换行时用双引号包裹 */
    private String csv(String value) {
        if (value == null) {
            return "";
        }
        String v = value.replace("\"", "\"\"");
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v + "\"";
        }
        return v;
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case 1 -> "在读";
            case 2 -> "休学";
            case 3 -> "毕业";
            default -> "未知";
        };
    }
}
