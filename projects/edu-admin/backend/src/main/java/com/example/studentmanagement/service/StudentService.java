package com.example.studentmanagement.service;

import com.example.studentmanagement.common.ExcelUtils;
import com.example.studentmanagement.common.GradeUtils;
import com.example.studentmanagement.common.PageResult;
import com.example.studentmanagement.dto.StudentDetail;
import com.example.studentmanagement.dto.StudentQuery;
import com.example.studentmanagement.dto.StudentRequest;
import com.example.studentmanagement.entity.SchoolClass;
import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.mapper.ClassMapper;
import com.example.studentmanagement.mapper.ScoreMapper;
import com.example.studentmanagement.mapper.StudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class StudentService {

    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Set<String> STATUSES = Set.of("在读", "休学", "毕业", "退学");

    private final StudentMapper studentMapper;
    private final ClassMapper classMapper;
    private final ScoreMapper scoreMapper;

    public StudentService(StudentMapper studentMapper, ClassMapper classMapper, ScoreMapper scoreMapper) {
        this.studentMapper = studentMapper;
        this.classMapper = classMapper;
        this.scoreMapper = scoreMapper;
    }

    public PageResult<Student> page(StudentQuery query) {
        query.normalize();
        long total = studentMapper.count(query);
        List<Student> records = total == 0 ? List.of() : studentMapper.search(query);
        return PageResult.of(records, total, query.getPage(), query.getSize());
    }

    public Student get(Long id) {
        Student student = studentMapper.findById(id);
        if (student == null) throw new IllegalArgumentException("学生记录不存在");
        return student;
    }

    public StudentDetail detail(Long id) {
        Student student = get(id);
        List<Score> scores = scoreMapper.findByStudentId(id);
        double scoreSum = 0;
        double totalCredit = 0;
        double passedCredit = 0;
        for (Score score : scores) {
            if (score.getScore() != null) scoreSum += score.getScore().doubleValue();
            double credit = score.getCredit() == null ? 0 : score.getCredit().doubleValue();
            totalCredit += credit;
            if (score.getScore() != null && score.getScore().doubleValue() >= 60) passedCredit += credit;
        }
        StudentDetail detail = new StudentDetail();
        detail.setStudent(student);
        detail.setScores(scores);
        detail.setCourseCount(scores.size());
        detail.setAvgScore(scores.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(scoreSum / scores.size()).setScale(1, RoundingMode.HALF_UP));
        detail.setTotalCredit(BigDecimal.valueOf(totalCredit).setScale(1, RoundingMode.HALF_UP));
        detail.setPassedCredit(BigDecimal.valueOf(passedCredit).setScale(1, RoundingMode.HALF_UP));
        detail.setGpa(GradeUtils.gpa(scores));
        return detail;
    }

    @Transactional
    public Student create(StudentRequest request) {
        validate(request, null);
        Student student = convert(request);
        studentMapper.insert(student);
        return studentMapper.findById(student.getId());
    }

    @Transactional
    public Student update(Long id, StudentRequest request) {
        get(id);
        validate(request, id);
        Student student = convert(request);
        student.setId(id);
        studentMapper.update(student);
        return studentMapper.findById(id);
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        scoreMapper.deleteByStudentIds(List.of(id));
        studentMapper.deleteById(id);
    }

    @Transactional
    public int batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) throw new IllegalArgumentException("请先选择要删除的学生");
        scoreMapper.deleteByStudentIds(ids);
        return studentMapper.deleteByIds(ids);
    }

    public List<Student> export(StudentQuery query) {
        query.setLimit(10000);
        query.setOffset(0);
        return studentMapper.search(query);
    }

    public List<String> majors() {
        return studentMapper.findMajors();
    }

    public Map<String, Object> importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("请选择要导入的 Excel 文件");
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls")) {
            throw new IllegalArgumentException("仅支持 .xlsx / .xls 格式的 Excel 文件");
        }
        List<ExcelUtils.ImportedStudent> rows;
        try {
            rows = ExcelUtils.readStudents(file.getInputStream());
        } catch (IOException e) {
            throw new IllegalArgumentException("读取 Excel 失败，请检查文件是否损坏");
        }
        Map<String, Long> classIndex = new LinkedHashMap<>();
        for (SchoolClass schoolClass : classMapper.findAll("")) {
            classIndex.put(schoolClass.getClassName(), schoolClass.getId());
            classIndex.putIfAbsent(schoolClass.getClassNo(), schoolClass.getId());
        }

        int success = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ExcelUtils.ImportedStudent row = rows.get(i);
            int rowNo = i + 2;
            try {
                StudentRequest request = toRequest(row, classIndex);
                validate(request, null);
                studentMapper.insert(convert(request));
                success++;
            } catch (IllegalArgumentException e) {
                if (studentMapper.findByStudentNo(row.studentNo() == null ? "" : row.studentNo().trim()) != null) {
                    skipped++;
                } else {
                    errors.add("第 " + rowNo + " 行：" + e.getMessage());
                }
                if (errors.size() >= 20) {
                    errors.add("错误较多，仅展示前 20 条");
                    break;
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", rows.size());
        result.put("successCount", success);
        result.put("skipCount", skipped);
        result.put("failCount", rows.size() - success - skipped);
        result.put("errors", errors);
        return result;
    }

    private StudentRequest toRequest(ExcelUtils.ImportedStudent row, Map<String, Long> classIndex) {
        StudentRequest request = new StudentRequest();
        request.setStudentNo(trim(row.studentNo()));
        request.setName(trim(row.name()));
        request.setGender(normalizeGender(row.gender()));
        request.setAge(row.age());
        request.setMajor(trim(row.major()));
        request.setAdmissionDate(row.admissionDate());
        request.setStatus(trim(row.status()));
        request.setPhone(trim(row.phone()));
        request.setEmail(trim(row.email()));

        String className = trim(row.className());
        if (!className.isEmpty()) {
            Long classId = classIndex.get(className);
            if (classId == null) throw new IllegalArgumentException("班级不存在：" + className);
            request.setClassId(classId);
        }
        if (request.getStudentNo().isEmpty()) throw new IllegalArgumentException("学号不能为空");
        if (request.getName().isEmpty()) throw new IllegalArgumentException("姓名不能为空");
        if (request.getGender().isEmpty()) throw new IllegalArgumentException("性别不能为空");
        if (request.getMajor().isEmpty()) throw new IllegalArgumentException("专业不能为空");
        if (request.getPhone().isEmpty()) throw new IllegalArgumentException("手机号不能为空");
        if (request.getAge() == null) throw new IllegalArgumentException("年龄不能为空");
        return request;
    }

    private String normalizeGender(String gender) {
        String value = trim(gender);
        if ("M".equalsIgnoreCase(value) || "male".equalsIgnoreCase(value)) return "男";
        if ("F".equalsIgnoreCase(value) || "female".equalsIgnoreCase(value)) return "女";
        return value;
    }

    private void validate(StudentRequest request, Long excludeId) {
        if (!PHONE.matcher(trim(request.getPhone())).matches()) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
        Student sameNo = studentMapper.findByStudentNo(trim(request.getStudentNo()));
        if (sameNo != null && !sameNo.getId().equals(excludeId)) {
            throw new IllegalArgumentException("学号 " + request.getStudentNo() + " 已存在");
        }
        if (request.getClassId() != null && classMapper.findById(request.getClassId()) == null) {
            throw new IllegalArgumentException("所选班级不存在");
        }
        if (request.getAge() != null && (request.getAge() < 10 || request.getAge() > 100)) {
            throw new IllegalArgumentException("年龄需在 10-100 之间");
        }
    }

    private Student convert(StudentRequest request) {
        Student student = new Student();
        student.setStudentNo(trim(request.getStudentNo()));
        student.setName(trim(request.getName()));
        student.setGender(normalizeGender(request.getGender()));
        student.setAge(request.getAge());
        student.setMajor(trim(request.getMajor()));
        student.setClassId(request.getClassId());
        student.setPhone(trim(request.getPhone()));
        student.setEmail(trim(request.getEmail()));
        student.setAdmissionDate(request.getAdmissionDate());
        student.setBirthday(request.getBirthday());
        student.setStatus(STATUSES.contains(trim(request.getStatus())) ? trim(request.getStatus()) : "在读");
        student.setAddress(trim(request.getAddress()));
        student.setRemark(trim(request.getRemark()));
        return student;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    /** 供导入模板下载使用的表头。 */
    public Set<String> statusOptions() {
        return new LinkedHashSet<>(STATUSES);
    }
}
