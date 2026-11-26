package com.example.sims.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 学生自助注册请求参数
 * <p>
 * 注册时需要输入学号和姓名，系统校验学号与姓名是否与管理员录入的学生信息一致，
 * 校验通过后才允许绑定一个登录账号。
 */
public class RegisterDTO {

    @NotBlank(message = "请输入学号")
    @Pattern(regexp = "^[0-9]{8,12}$", message = "学号应为8-12位数字")
    private String studentNo;

    @NotBlank(message = "请输入姓名")
    private String name;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 20, message = "密码长度应为6-20位")
    private String password;

    @NotBlank(message = "请再次输入密码")
    private String confirmPassword;

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
