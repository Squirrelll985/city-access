package com.example.sims.entity;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 班级实体，对应数据表 class_info
 * <p>说明：class 是 Java 关键字，因此实体类命名为 Clazz。
 */
public class Clazz {
    /** 主键 */
    private Integer id;

    /** 班级编号，如 20230101 */
    @NotBlank(message = "班级编号不能为空")
    private String classNo;

    /** 班级名称，如 2023级计算机网络技术1班 */
    @NotBlank(message = "班级名称不能为空")
    @Size(max = 50, message = "班级名称不能超过50个字符")
    private String className;

    /** 年级，如 2023 */
    @NotBlank(message = "年级不能为空")
    private String grade;

    /** 所属专业 */
    @NotBlank(message = "专业不能为空")
    private String major;

    /** 班主任 */
    private String headTeacher;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 非数据表字段：统计班级人数时使用 */
    private Integer studentCount;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getClassNo() {
        return classNo;
    }

    public void setClassNo(String classNo) {
        this.classNo = classNo;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public String getHeadTeacher() {
        return headTeacher;
    }

    public void setHeadTeacher(String headTeacher) {
        this.headTeacher = headTeacher;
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

    public Integer getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(Integer studentCount) {
        this.studentCount = studentCount;
    }
}
