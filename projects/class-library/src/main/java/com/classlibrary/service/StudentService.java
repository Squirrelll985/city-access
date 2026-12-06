package com.classlibrary.service;

import com.classlibrary.dao.StudentDao;
import com.classlibrary.model.Student;

import java.sql.SQLException;
import java.util.List;

/**
 * 学生业务逻辑层
 */
public class StudentService {

    private final StudentDao studentDao = new StudentDao();

    public List<Student> findAll() throws SQLException {
        return studentDao.findAll();
    }

    public List<Student> search(String keyword) throws SQLException {
        if (keyword == null || keyword.trim().isEmpty()) {
            return studentDao.findAll();
        }
        return studentDao.search(keyword.trim());
    }

    public Student findById(int id) throws SQLException {
        return studentDao.findById(id);
    }

    /**
     * 添加学生
     */
    public String addStudent(Student student) throws SQLException {
        if (student.getStudentCode() == null || student.getStudentCode().trim().isEmpty()) {
            return "学生编号不能为空";
        }
        if (student.getName() == null || student.getName().trim().isEmpty()) {
            return "姓名不能为空";
        }
        int id = studentDao.insert(student);
        return id > 0 ? null : "添加失败";
    }

    /**
     * 修改学生
     */
    public String updateStudent(Student student) throws SQLException {
        if (student.getId() == null) {
            return "请选择要修改的学生";
        }
        if (student.getStudentCode() == null || student.getStudentCode().trim().isEmpty()) {
            return "学生编号不能为空";
        }
        if (student.getName() == null || student.getName().trim().isEmpty()) {
            return "姓名不能为空";
        }
        boolean success = studentDao.update(student);
        return success ? null : "修改失败";
    }

    /**
     * 删除学生
     */
    public String deleteStudent(int id) throws SQLException {
        int unreturned = studentDao.countUnreturnedByStudentId(id);
        if (unreturned > 0) {
            return "该学生存在未归还的借阅记录，无法删除";
        }
        boolean success = studentDao.delete(id);
        return success ? null : "删除失败，学生可能不存在";
    }
}
