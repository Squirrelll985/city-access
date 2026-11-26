package com.example.studentmanagement.config;

import com.example.studentmanagement.common.PasswordEncoder;
import com.example.studentmanagement.entity.*;
import com.example.studentmanagement.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * 演示数据初始化：
 * 1. 保证 admin / teacher / demo 三个账号存在，并把历史明文密码升级为 PBKDF2；
 * 2. 首次运行时生成班级、课程、学生、成绩、日志等演示数据（不会覆盖已有业务数据）。
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final Random RANDOM = new Random(20261026L);

    private record ClassSeed(String no, String name, int year, String major, String teacher) {
    }

    private static final List<ClassSeed> CLASSES = List.of(
            new ClassSeed("RJ2301", "软件工程2023级1班", 2023, "软件工程", "王建国"),
            new ClassSeed("JS2302", "计算机科学与技术2023级2班", 2023, "计算机科学与技术", "李娜"),
            new ClassSeed("RJ2401", "软件工程2024级1班", 2024, "软件工程", "张伟"),
            new ClassSeed("DS2401", "数据科学与大数据技术2024级1班", 2024, "数据科学与大数据技术", "陈静"),
            new ClassSeed("AI2501", "人工智能2025级1班", 2025, "人工智能", "孙磊")
    );

    private record CourseSeed(String no, String name, String credit, int hours, String teacher,
                              String semester, String type) {
    }

    private static final List<CourseSeed> COURSES = List.of(
            new CourseSeed("CS101", "程序设计基础", "4.0", 64, "张伟", "2025-2026-1", "必修"),
            new CourseSeed("CS102", "数据结构", "4.0", 64, "李娜", "2025-2026-1", "必修"),
            new CourseSeed("CS201", "数据库原理", "3.0", 48, "王强", "2025-2026-1", "必修"),
            new CourseSeed("CS202", "计算机网络", "3.0", 48, "刘洋", "2025-2026-1", "必修"),
            new CourseSeed("CS203", "操作系统", "3.5", 56, "陈静", "2025-2026-1", "必修"),
            new CourseSeed("CS301", "软件工程", "2.5", 40, "赵敏", "2025-2026-1", "必修"),
            new CourseSeed("CS302", "人工智能导论", "2.5", 40, "孙磊", "2025-2026-2", "选修"),
            new CourseSeed("CS303", "Web前端开发", "2.0", 32, "周婷", "2025-2026-2", "选修")
    );

    private static final String[][] NAMES = {
            {"张浩然", "李思雨", "王梓涵", "陈欣怡", "刘宇航", "赵子轩"},
            {"孙雨桐", "周俊杰", "吴佳琪", "郑一鸣", "冯诗涵", "何俊豪"},
            {"许静雯", "曹子墨", "邓紫萱", "林明轩", "罗若曦", "高天佑"},
            {"梁梦洁", "宋博文", "郑雨欣", "谢嘉豪", "唐小雪", "许志远"},
            {"韩语彤", "冯皓轩", "曹思远", "邓雅静", "彭晨曦", "蒋文博"}
    };

    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final CourseMapper courseMapper;
    private final StudentMapper studentMapper;
    private final ScoreMapper scoreMapper;
    private final OperationLogMapper logMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo.seed:true}")
    private boolean seedDemo;

    public DataInitializer(UserMapper userMapper, ClassMapper classMapper, CourseMapper courseMapper,
                           StudentMapper studentMapper, ScoreMapper scoreMapper,
                           OperationLogMapper logMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.courseMapper = courseMapper;
        this.studentMapper = studentMapper;
        this.scoreMapper = scoreMapper;
        this.logMapper = logMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureUser("admin", "系统管理员", "ADMIN");
        ensureUser("teacher", "王建国", "TEACHER");
        ensureUser("demo", "演示账号", "TEACHER");

        if (!seedDemo) return;
        try {
            if (classMapper.findAll("").isEmpty()) seedClasses();
            if (courseMapper.findAll("", "").isEmpty()) seedCourses();
            if (studentMapper.countAll() < 10) seedStudents();
            List<SchoolClass> classes = classMapper.findAll("");
            if (!classes.isEmpty()) {
                studentMapper.assignMissingClass(classes.get(classes.size() - 1).getId());
            }
            studentMapper.repairInvalidAges();
            if (scoreMapper.countAll() == 0) seedScores();
            if (logMapper.recent(1).isEmpty()) seedLogs();
        } catch (RuntimeException e) {
            log.warn("演示数据初始化跳过: {}", e.getMessage());
        }
    }

    private void ensureUser(String username, String displayName, String role) {
        User existing = userMapper.findByUsername(username);
        if (existing == null) {
            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(System.getenv("DEMO_ACCOUNT_PASSWORD")));
            user.setDisplayName(displayName);
            user.setRole(role);
            user.setStatus("ACTIVE");
            userMapper.insert(user);
            log.info("创建初始账号 {} / 123456（{}）", username, role);
            return;
        }
        if (!passwordEncoder.isEncoded(existing.getPassword())) {
            userMapper.updatePassword(existing.getId(), passwordEncoder.encode(existing.getPassword()));
        }
        if (existing.getRole() == null || !existing.getRole().equals(role)) {
            userMapper.updateRole(existing.getId(), role);
        }
    }

    private void seedClasses() {
        for (ClassSeed seed : CLASSES) {
            SchoolClass schoolClass = new SchoolClass();
            schoolClass.setClassNo(seed.no());
            schoolClass.setClassName(seed.name());
            schoolClass.setGradeYear(seed.year());
            schoolClass.setMajor(seed.major());
            schoolClass.setHeadTeacher(seed.teacher());
            classMapper.insert(schoolClass);
        }
    }

    private void seedCourses() {
        for (CourseSeed seed : COURSES) {
            Course course = new Course();
            course.setCourseNo(seed.no());
            course.setCourseName(seed.name());
            course.setCredit(new BigDecimal(seed.credit()));
            course.setHours(seed.hours());
            course.setTeacher(seed.teacher());
            course.setSemester(seed.semester());
            course.setCourseType(seed.type());
            courseMapper.insert(course);
        }
    }

    private void seedStudents() {
        List<SchoolClass> classes = classMapper.findAll("");
        int global = 0;
        for (int c = 0; c < classes.size() && c < NAMES.length; c++) {
            SchoolClass schoolClass = classes.get(c);
            for (int seq = 0; seq < NAMES[c].length; seq++) {
                global++;
                String studentNo = schoolClass.getGradeYear()
                        + String.format("%02d%02d", c + 1, seq + 1);
                if (studentMapper.findByStudentNo(studentNo) != null) continue;
                Student student = new Student();
                student.setStudentNo(studentNo);
                student.setName(NAMES[c][seq]);
                student.setGender(seq % 2 == 0 ? "男" : "女");
                student.setAge(2026 - schoolClass.getGradeYear() + 18);
                student.setMajor(schoolClass.getMajor());
                student.setClassId(schoolClass.getId());
                student.setPhone("139" + String.format("%08d", 10000000 + global));
                student.setEmail("stu" + studentNo + "@example.com");
                student.setAdmissionDate(LocalDate.of(schoolClass.getGradeYear(), 9, 1));
                student.setBirthday(LocalDate.of(schoolClass.getGradeYear() - 18, (global % 12) + 1, (global % 27) + 1));
                student.setStatus(global == 29 ? "毕业" : global == 27 ? "休学" : "在读");
                student.setAddress("湖南省长沙市岳麓区大学城 " + (100 + global) + " 号");
                student.setRemark(global % 7 == 0 ? "入学成绩优异" : null);
                studentMapper.insert(student);
            }
        }
    }

    private void seedScores() {
        List<Student> students = studentMapper.findAllBasic();
        List<Course> courses = courseMapper.findAll("", "");
        if (students.isEmpty() || courses.isEmpty()) return;
        for (int i = 0; i < students.size(); i++) {
            Student student = students.get(i);
            int courseCount = 4 + (i % 3);
            for (int j = 0; j < courseCount && j < courses.size(); j++) {
                Course course = courses.get((i + j * 2) % courses.size());
                if (scoreMapper.findByStudentAndCourse(student.getId(), course.getId()) != null) continue;
                Score score = new Score();
                score.setStudentId(student.getId());
                score.setCourseId(course.getId());
                int value = 58 + RANDOM.nextInt(43);
                score.setScore(BigDecimal.valueOf(value));
                score.setExamDate(examDate(course.getSemester()));
                score.setRemark(value < 60 ? "需参加补考" : null);
                scoreMapper.insert(score);
            }
        }
    }

    private LocalDate examDate(String semester) {
        try {
            String[] parts = semester.split("-");
            int endYear = Integer.parseInt(parts[1]);
            int term = Integer.parseInt(parts[2]);
            return LocalDate.of(endYear, term == 1 ? 1 : 6, 8 + RANDOM.nextInt(12));
        } catch (RuntimeException e) {
            return LocalDate.of(2026, 1, 10);
        }
    }

    private void seedLogs() {
        String[][] seeds = {
                {"admin", "系统", "系统初始化", "教务综合管理系统启动，演示数据加载完成"},
                {"admin", "学生管理", "新增学生", "新增学生：20230101 张浩然"},
                {"teacher", "成绩管理", "录入成绩", "为 20230101 张浩然 录入 程序设计基础 成绩"},
                {"teacher", "班级管理", "新增班级", "新增班级：软件工程2023级1班"},
                {"admin", "课程管理", "新增课程", "新增课程：CS201 数据库原理"},
                {"admin", "成绩管理", "导出成绩", "导出 2025-2026-1 学期成绩表"}
        };
        for (String[] seed : seeds) {
            OperationLog log = new OperationLog();
            log.setUsername(seed[0]);
            log.setModule(seed[1]);
            log.setAction(seed[2]);
            log.setDetail(seed[3]);
            log.setIp("127.0.0.1");
            logMapper.insert(log);
        }
    }
}
