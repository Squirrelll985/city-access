package com.example.studentmanagement.common;

import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.entity.Student;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Excel 导入导出工具（Apache POI）。
 * 导出文件可直接用 Excel / WPS 打开；导入按表头名称识别列，容错性更好。
 */
public final class ExcelUtils {

    private ExcelUtils() {
    }

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static final String[] STUDENT_HEADERS = {
            "学号", "姓名", "性别", "年龄", "专业", "班级", "手机号", "邮箱", "入学日期", "状态", "家庭住址"
    };

    public record ImportedStudent(String studentNo, String name, String gender, Integer age,
                                  String major, String className, String phone, String email,
                                  LocalDate admissionDate, String status) {
    }

    public static byte[] exportStudents(List<Student> students) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("学生信息");
            CellStyle header = headerStyle(wb);
            Row head = sheet.createRow(0);
            for (int i = 0; i < STUDENT_HEADERS.length; i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(STUDENT_HEADERS[i]);
                cell.setCellStyle(header);
            }
            int rowIndex = 1;
            for (Student s : students) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(nvl(s.getStudentNo()));
                row.createCell(1).setCellValue(nvl(s.getName()));
                row.createCell(2).setCellValue(nvl(s.getGender()));
                if (s.getAge() != null) row.createCell(3).setCellValue(s.getAge());
                row.createCell(4).setCellValue(nvl(s.getMajor()));
                row.createCell(5).setCellValue(nvl(s.getClassName()));
                row.createCell(6).setCellValue(nvl(s.getPhone()));
                row.createCell(7).setCellValue(nvl(s.getEmail()));
                row.createCell(8).setCellValue(s.getAdmissionDate() == null ? "" : s.getAdmissionDate().format(DATE_FMT));
                row.createCell(9).setCellValue(nvl(s.getStatus()));
                row.createCell(10).setCellValue(nvl(s.getAddress()));
            }
            autoSize(sheet, STUDENT_HEADERS.length);
            sheet.createFreezePane(0, 1);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("导出学生数据失败", e);
        }
    }

    public static byte[] exportScores(List<Score> scores) {
        String[] headers = {"学号", "姓名", "班级", "课程编号", "课程名称", "学分", "学期", "成绩", "等级", "考试日期", "备注"};
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("成绩单");
            CellStyle header = headerStyle(wb);
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(header);
            }
            int rowIndex = 1;
            for (Score s : scores) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(nvl(s.getStudentNo()));
                row.createCell(1).setCellValue(nvl(s.getStudentName()));
                row.createCell(2).setCellValue(nvl(s.getClassName()));
                row.createCell(3).setCellValue(nvl(s.getCourseNo()));
                row.createCell(4).setCellValue(nvl(s.getCourseName()));
                if (s.getCredit() != null) row.createCell(5).setCellValue(s.getCredit().doubleValue());
                row.createCell(6).setCellValue(nvl(s.getSemester()));
                if (s.getScore() != null) row.createCell(7).setCellValue(s.getScore().doubleValue());
                row.createCell(8).setCellValue(nvl(s.getGrade()));
                row.createCell(9).setCellValue(s.getExamDate() == null ? "" : s.getExamDate().format(DATE_FMT));
                row.createCell(10).setCellValue(nvl(s.getRemark()));
            }
            autoSize(sheet, headers.length);
            sheet.createFreezePane(0, 1);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("导出成绩数据失败", e);
        }
    }

    public static byte[] studentTemplate() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("学生导入模板");
            CellStyle header = headerStyle(wb);
            Row head = sheet.createRow(0);
            for (int i = 0; i < STUDENT_HEADERS.length; i++) {
                Cell cell = head.createCell(i);
                cell.setCellValue(STUDENT_HEADERS[i]);
                cell.setCellStyle(header);
            }
            Row sample = sheet.createRow(1);
            String[] demo = {"20260101", "示例学生", "男", "18", "软件工程", "软件工程2026级1班",
                    "19900000001", "demo@example.com", "2026-09-01", "在读", "示例地址"};
            for (int i = 0; i < demo.length; i++) sample.createCell(i).setCellValue(demo[i]);
            autoSize(sheet, STUDENT_HEADERS.length);
            sheet.createFreezePane(0, 1);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("生成导入模板失败", e);
        }
    }

    public static List<ImportedStudent> readStudents(InputStream in) {
        try (Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null || sheet.getLastRowNum() < 1) {
                throw new IllegalArgumentException("Excel 中没有可导入的数据");
            }
            Row headerRow = sheet.getRow(0);
            Map<String, Integer> columns = new LinkedHashMap<>();
            DataFormatter formatter = new DataFormatter();
            for (Cell cell : headerRow) {
                columns.put(formatter.formatCellValue(cell).trim(), cell.getColumnIndex());
            }
            if (!columns.containsKey("学号") || !columns.containsKey("姓名")) {
                throw new IllegalArgumentException("导入模板不正确，至少需要“学号”“姓名”两列，请下载模板后填写");
            }
            List<ImportedStudent> result = new ArrayList<>();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String studentNo = text(row, columns.get("学号"), formatter);
                String name = text(row, columns.get("姓名"), formatter);
                if (studentNo.isEmpty() && name.isEmpty()) continue;
                result.add(new ImportedStudent(
                        studentNo,
                        name,
                        text(row, columns.get("性别"), formatter),
                        integer(row, columns.get("年龄"), formatter),
                        text(row, columns.get("专业"), formatter),
                        text(row, columns.get("班级"), formatter),
                        text(row, columns.get("手机号"), formatter),
                        text(row, columns.get("邮箱"), formatter),
                        date(row, columns.get("入学日期"), formatter),
                        text(row, columns.get("状态"), formatter)
                ));
            }
            return result;
        } catch (IOException e) {
            throw new IllegalArgumentException("Excel 文件无法解析，请使用 .xlsx 格式");
        }
    }

    private static String text(Row row, Integer index, DataFormatter formatter) {
        if (index == null) return "";
        Cell cell = row.getCell(index);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private static Integer integer(Row row, Integer index, DataFormatter formatter) {
        String value = text(row, index, formatter);
        if (value.isEmpty()) return null;
        try {
            return (int) Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate date(Row row, Integer index, DataFormatter formatter) {
        if (index == null) return null;
        Cell cell = row.getCell(index);
        if (cell == null) return null;
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        String value = formatter.formatCellValue(cell).trim();
        if (value.isEmpty()) return null;
        try {
            return LocalDate.parse(value.replace('/', '-'));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static CellStyle headerStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private static void autoSize(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
            int width = Math.min(Math.max(sheet.getColumnWidth(i) + 900, 2600), 12000);
            sheet.setColumnWidth(i, width);
        }
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String nvl(BigDecimal value) {
        return value == null ? "" : value.toString();
    }
}
