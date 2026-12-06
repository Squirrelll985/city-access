package com.material.platform.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.material.platform.common.BusinessException;
import com.material.platform.entity.ExpData;
import com.material.platform.entity.ExpDataFieldTemplate;
import com.material.platform.entity.ExpProject;
import com.material.platform.mapper.ExpDataMapper;
import com.material.platform.mapper.ExpProjectMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ExpDataService {

    private final ExpDataMapper dataMapper;
    private final ExpProjectMapper projectMapper;
    private final ExperimentTypeService experimentTypeService;
    private final ObjectMapper objectMapper;

    public Page<ExpData> page(Long projectId, String sampleNo, String batchNo,
                              LocalDate testDateStart, LocalDate testDateEnd, Integer isAbnormal,
                              int current, int size) {
        assertProjectAccess(projectId);
        LambdaQueryWrapper<ExpData> q = new LambdaQueryWrapper<>();
        applyDataFilters(q, projectId, sampleNo, batchNo, testDateStart, testDateEnd, isAbnormal);
        q.orderByDesc(ExpData::getTestDate);
        return dataMapper.selectPage(new Page<>(current, size), q);
    }

    private void applyDataFilters(LambdaQueryWrapper<ExpData> q, Long projectId, String sampleNo, String batchNo,
                                LocalDate testDateStart, LocalDate testDateEnd, Integer isAbnormal) {
        q.eq(ExpData::getProjectId, projectId);
        if (StringUtils.hasText(sampleNo)) {
            q.like(ExpData::getSampleNo, sampleNo);
        }
        if (StringUtils.hasText(batchNo)) {
            q.like(ExpData::getBatchNo, batchNo);
        }
        if (testDateStart != null) {
            q.ge(ExpData::getTestDate, testDateStart);
        }
        if (testDateEnd != null) {
            q.le(ExpData::getTestDate, testDateEnd);
        }
        if (isAbnormal != null) {
            q.eq(ExpData::getIsAbnormal, isAbnormal);
        }
    }

    public ExpData getById(Long id) {
        ExpData d = dataMapper.selectById(id);
        if (d == null) {
            throw new BusinessException("数据不存在");
        }
        assertProjectAccess(d.getProjectId());
        return d;
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(ExpData data) {
        assertProjectAccess(data.getProjectId());
        validateJson(data);
        data.setInputUserId(SecurityUtils.currentUserId());
        data.setInputTime(LocalDateTime.now());
        if (data.getIsAbnormal() == null) {
            data.setIsAbnormal(0);
        }
        if (data.getId() == null) {
            checkSampleUnique(data.getProjectId(), data.getSampleNo(), null);
            dataMapper.insert(data);
        } else {
            ExpData old = dataMapper.selectById(data.getId());
            if (old == null || !old.getProjectId().equals(data.getProjectId())) {
                throw new BusinessException("数据非法");
            }
            checkSampleUnique(data.getProjectId(), data.getSampleNo(), data.getId());
            dataMapper.updateById(data);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ExpData d = getById(id);
        dataMapper.deleteById(d.getId());
    }

    private void checkSampleUnique(Long projectId, String sampleNo, Long excludeId) {
        LambdaQueryWrapper<ExpData> q = new LambdaQueryWrapper<ExpData>()
                .eq(ExpData::getProjectId, projectId)
                .eq(ExpData::getSampleNo, sampleNo);
        if (excludeId != null) {
            q.ne(ExpData::getId, excludeId);
        }
        if (dataMapper.selectCount(q) > 0) {
            throw new BusinessException("同项目下样本编号已存在");
        }
    }

    private void assertProjectAccess(Long projectId) {
        ExpProject p = projectMapper.selectById(projectId);
        if (p == null) {
            throw new BusinessException("项目不存在");
        }
        if (!p.getCreatorId().equals(SecurityUtils.currentUserId())) {
            throw new BusinessException("无权操作该项目数据");
        }
    }

    /** 审核员/管理员查看数据 */
    public ExpData getByIdAuditor(Long id) {
        ExpData d = dataMapper.selectById(id);
        if (d == null) {
            throw new BusinessException("数据不存在");
        }
        return d;
    }

    public Page<ExpData> pageAuditor(Long projectId, String sampleNo, String batchNo,
                                     LocalDate testDateStart, LocalDate testDateEnd, Integer isAbnormal,
                                     int current, int size) {
        LambdaQueryWrapper<ExpData> q = new LambdaQueryWrapper<>();
        applyDataFilters(q, projectId, sampleNo, batchNo, testDateStart, testDateEnd, isAbnormal);
        q.orderByDesc(ExpData::getTestDate);
        return dataMapper.selectPage(new Page<>(current, size), q);
    }

    /** Excel 导入模板（含表头 + 一行示例） */
    public byte[] downloadImportTemplate(Long projectId) throws IOException {
        assertProjectAccess(projectId);
        ExpProject p = projectMapper.selectById(projectId);
        List<ExpDataFieldTemplate> tpls = experimentTypeService.listTemplates(p.getExperimentTypeId());
        List<List<String>> head = new ArrayList<>();
        head.add(List.of("样本编号"));
        head.add(List.of("批次"));
        head.add(List.of("检测日期"));
        for (ExpDataFieldTemplate t : tpls) {
            head.add(List.of(t.getFieldName() + (t.getUnit() != null ? "(" + t.getUnit() + ")" : "")));
        }
        List<String> line = new ArrayList<>();
        line.add("S001");
        line.add("B2026-01");
        line.add(LocalDate.now().toString());
        for (ExpDataFieldTemplate t : tpls) {
            line.add("number".equals(t.getFieldType()) ? "0" : "示例文本");
        }
        List<List<String>> rows = new ArrayList<>();
        rows.add(line);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        EasyExcel.write(bos)
                .head(head)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("导入模板")
                .doWrite(rows);
        return bos.toByteArray();
    }

    private void validateJson(ExpData data) throws BusinessException {
        ExpProject p = projectMapper.selectById(data.getProjectId());
        List<ExpDataFieldTemplate> tpls = experimentTypeService.listTemplates(p.getExperimentTypeId());
        Map<String, Object> map;
        try {
            map = objectMapper.readValue(data.getDataJson(), new TypeReference<>() {});
        } catch (Exception e) {
            throw new BusinessException("dataJson 不是合法 JSON");
        }
        for (ExpDataFieldTemplate t : tpls) {
            Object v = map.get(t.getFieldCode());
            if (t.getIsRequired() != null && t.getIsRequired() == 1) {
                if (v == null || (v instanceof String s && !StringUtils.hasText(s))) {
                    throw new BusinessException("字段必填: " + t.getFieldName());
                }
            }
            if (v == null) {
                continue;
            }
            if ("number".equals(t.getFieldType())) {
                try {
                    new BigDecimal(v.toString());
                } catch (Exception e) {
                    throw new BusinessException("字段必须为数字: " + t.getFieldName());
                }
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(Long projectId, MultipartFile file) throws IOException {
        assertProjectAccess(projectId);
        ExpProject p = projectMapper.selectById(projectId);
        List<ExpDataFieldTemplate> tpls = experimentTypeService.listTemplates(p.getExperimentTypeId());
        List<String> errors = new ArrayList<>();
        List<Map<Integer, String>> rows = EasyExcel.read(file.getInputStream())
                .sheet()
                .doReadSync();

        if (rows.isEmpty()) {
            throw new BusinessException("Excel 无数据");
        }
        Map<Integer, String> header = rows.get(0);
        Map<String, Integer> colIndex = new HashMap<>();
        header.forEach((idx, name) -> {
            if (name != null) {
                String trim = name.trim();
                for (ExpDataFieldTemplate t : tpls) {
                    if (t.getFieldName().equals(trim) || t.getFieldCode().equalsIgnoreCase(trim)) {
                        colIndex.put(t.getFieldCode(), idx);
                        break;
                    }
                }
                if ("样本编号".equals(trim) || "sampleNo".equalsIgnoreCase(trim)) {
                    colIndex.put("_sampleNo", idx);
                }
                if ("批次".equals(trim) || "batchNo".equalsIgnoreCase(trim)) {
                    colIndex.put("_batchNo", idx);
                }
                if ("检测日期".equals(trim) || "testDate".equalsIgnoreCase(trim)) {
                    colIndex.put("_testDate", idx);
                }
            }
        });
        if (!colIndex.containsKey("_sampleNo")) {
            throw new BusinessException("Excel 必须包含「样本编号」列");
        }
        int ok = 0;
        for (int i = 1; i < rows.size(); i++) {
            Map<Integer, String> row = rows.get(i);
            try {
                ExpData d = new ExpData();
                d.setProjectId(projectId);
                d.setSampleNo(cell(row, colIndex.get("_sampleNo")));
                if (!StringUtils.hasText(d.getSampleNo())) {
                    errors.add("第" + (i + 1) + "行: 样本编号为空");
                    continue;
                }
                d.setBatchNo(colIndex.containsKey("_batchNo") ? cell(row, colIndex.get("_batchNo")) : null);
                String td = colIndex.containsKey("_testDate") ? cell(row, colIndex.get("_testDate")) : null;
                d.setTestDate(td != null && !td.isEmpty() ? LocalDate.parse(td, DateTimeFormatter.ISO_LOCAL_DATE) : LocalDate.now());
                Map<String, Object> dyn = new LinkedHashMap<>();
                for (ExpDataFieldTemplate t : tpls) {
                    Integer cix = colIndex.get(t.getFieldCode());
                    if (cix != null) {
                        String val = cell(row, cix);
                        if (StringUtils.hasText(val)) {
                            dyn.put(t.getFieldCode(), val);
                        }
                    }
                }
                d.setDataJson(objectMapper.writeValueAsString(dyn));
                d.setRemark(null);
                validateJson(d);
                checkSampleUnique(projectId, d.getSampleNo(), null);
                d.setInputUserId(SecurityUtils.currentUserId());
                d.setInputTime(LocalDateTime.now());
                d.setIsAbnormal(0);
                dataMapper.insert(d);
                ok++;
            } catch (Exception e) {
                errors.add("第" + (i + 1) + "行: " + e.getMessage());
            }
        }
        Map<String, Object> res = new HashMap<>();
        res.put("successCount", ok);
        res.put("errors", errors);
        return res;
    }

    private String cell(Map<Integer, String> row, Integer idx) {
        if (idx == null) {
            return null;
        }
        String v = row.get(idx);
        return v == null ? null : v.trim();
    }

    public List<ExpData> listByProject(Long projectId) {
        return dataMapper.selectList(new LambdaQueryWrapper<ExpData>()
                .eq(ExpData::getProjectId, projectId)
                .orderByAsc(ExpData::getId));
    }

    public byte[] exportExcel(Long projectId) throws IOException {
        assertProjectAccess(projectId);
        ExpProject p = projectMapper.selectById(projectId);
        List<ExpDataFieldTemplate> tpls = experimentTypeService.listTemplates(p.getExperimentTypeId());
        List<ExpData> list = listByProject(projectId);
        List<List<String>> head = new ArrayList<>();
        head.add(List.of("样本编号"));
        head.add(List.of("批次"));
        head.add(List.of("检测日期"));
        for (ExpDataFieldTemplate t : tpls) {
            head.add(List.of(t.getFieldName() + (t.getUnit() != null ? "(" + t.getUnit() + ")" : "")));
        }
        head.add(List.of("备注"));
        head.add(List.of("是否异常"));
        List<List<String>> rows = new ArrayList<>();
        for (ExpData d : list) {
            Map<String, Object> dj;
            try {
                dj = objectMapper.readValue(d.getDataJson(), new TypeReference<>() {});
            } catch (Exception e) {
                dj = Map.of();
            }
            List<String> line = new ArrayList<>();
            line.add(d.getSampleNo());
            line.add(d.getBatchNo());
            line.add(d.getTestDate() != null ? d.getTestDate().toString() : "");
            for (ExpDataFieldTemplate t : tpls) {
                Object v = dj.get(t.getFieldCode());
                line.add(v != null ? v.toString() : "");
            }
            line.add(d.getRemark());
            line.add(d.getIsAbnormal() != null && d.getIsAbnormal() == 1 ? "是" : "否");
            rows.add(line);
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        EasyExcel.write(bos)
                .head(head)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("数据")
                .doWrite(rows);
        return bos.toByteArray();
    }
}
