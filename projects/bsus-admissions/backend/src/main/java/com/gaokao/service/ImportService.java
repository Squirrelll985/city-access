package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.entity.University;
import com.gaokao.mapper.UniversityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Excel 批量导入院校数据
 * 表头（第 1 行）：院校名称 | 省份 | 城市 | 层次 | 类型 | 是否双一流 | 官网 | 简介
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImportService {

    private final UniversityMapper universityMapper;

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importUniversity(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.of("请选择要上传的 Excel 文件");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !(filename.endsWith(".xlsx") || filename.endsWith(".xls"))) {
            throw BizException.of("只支持 .xlsx / .xls 格式的文件");
        }

        int total = 0;
        int success = 0;
        List<Map<String, Object>> failures = new ArrayList<>();

        try (InputStream in = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(in)) {

            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String name = formatter.formatCellValue(cell(row, 0)).trim();
                if (name.isEmpty()) {
                    continue;
                }
                total++;
                try {
                    String province = trim(formatter, row, 1);
                    String city = trim(formatter, row, 2);
                    String level = trim(formatter, row, 3);
                    String type = trim(formatter, row, 4);
                    String doubleFirst = trim(formatter, row, 5);
                    String website = trim(formatter, row, 6);
                    String intro = trim(formatter, row, 7);

                    University university = universityMapper.selectOne(
                            Wrappers.<University>lambdaQuery().eq(University::getName, name));
                    boolean isUpdate = university != null;
                    if (!isUpdate) {
                        university = new University();
                        university.setName(name);
                        university.setStatus(1);
                    }
                    university.setProvince(emptyToNull(province));
                    university.setCity(emptyToNull(city));
                    university.setLevel(emptyToNull(level));
                    university.setType(emptyToNull(type));
                    university.setIsDoubleFirst("是".equals(doubleFirst) || "1".equals(doubleFirst) ? 1 : 0);
                    university.setWebsite(emptyToNull(website));
                    university.setIntro(emptyToNull(intro));

                    if (isUpdate) {
                        universityMapper.updateById(university);
                    } else {
                        universityMapper.insert(university);
                    }
                    success++;
                } catch (Exception e) {
                    Map<String, Object> failure = new LinkedHashMap<>();
                    failure.put("row", i + 1);
                    failure.put("name", name);
                    failure.put("reason", e.getMessage());
                    failures.add(failure);
                }
            }
        } catch (IllegalStateException e) {
            throw BizException.of("文件解析失败，请确认是标准的 Excel 文件");
        } catch (Exception e) {
            log.error("导入院校数据失败", e);
            throw BizException.of("文件解析失败：" + e.getMessage());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("success", success);
        result.put("failed", failures.size());
        result.put("failures", failures);
        return result;
    }

    private Cell cell(Row row, int index) {
        Cell cell = row.getCell(index);
        return cell == null ? null : cell;
    }

    private String trim(DataFormatter formatter, Row row, int index) {
        Cell cell = cell(row, index);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private String emptyToNull(String s) {
        return StringUtils.hasText(s) ? s : null;
    }
}
