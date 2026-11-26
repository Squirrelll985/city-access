package com.example.sims.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;

/**
 * 成绩实体，对应数据表 score
 */
public class Score {
    /** 主键 */
    private Integer id;

    /** 学生ID（外键，关联 student 表） */
    @NotNull(message = "请选择学生")
    private Integer studentId;

    /** 课程ID（外键，关联 course 表） */
    @NotNull(message = "请选择课程")
    private Integer courseId;

    /** 学期，如 2024-2025-1 */
    @NotBlank(message = "学期不能为空")
    private String term;

    /** 成绩（0-100） */
    @NotNull(message = "成绩不能为空")
    @DecimalMin(value = "0", message = "成绩不能小于0")
    @DecimalMax(value = "100", message = "成绩不能大于100")
    private BigDecimal score;

    /** 考试日期 */
    private LocalDate examTime;

    /** 备注（如缺考、补考） */
    private String remark;

    /** 录入时间 */
    private LocalDateTime createTime;

    /** 非数据表字段：学号 */
    private String studentNo;

    /** 非数据表字段：学生姓名 */
    private String studentName;

    /** 非数据表字段：班级名称 */
    private String className;

    /** 非数据表字段：课程编号 */
    private String courseNo;

    /** 非数据表字段：课程名称 */
    private String courseName;

    /** 非数据表字段：学分 */
    private BigDecimal credit;

    /** 非数据表字段：任课教师 */
    private String teacher;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getStudentId() {
        return studentId;
    }

    public void setStudentId(Integer studentId) {
        this.studentId = studentId;
    }

    public Integer getCourseId() {
        return courseId;
    }

    public void setCourseId(Integer courseId) {
        this.courseId = courseId;
    }

    public String getTerm() {
        return term;
    }

    public void setTerm(String term) {
        this.term = term;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public LocalDate getExamTime() {
        return examTime;
    }

    public void setExamTime(LocalDate examTime) {
        this.examTime = examTime;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getCourseNo() {
        return courseNo;
    }

    public void setCourseNo(String courseNo) {
        this.courseNo = courseNo;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public BigDecimal getCredit() {
        return credit;
    }

    public void setCredit(BigDecimal credit) {
        this.credit = credit;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }
}
