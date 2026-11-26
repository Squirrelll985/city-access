package com.gaokao.service;

import com.gaokao.entity.VolunteerItem;
import com.gaokao.entity.VolunteerPlan;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 志愿方案导出 Word（.docx）
 */
@Service
public class WordExportService {

    public byte[] exportPlan(VolunteerPlan plan, List<VolunteerItem> items, Map<String, Object> risk)
            throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // 标题
            XWPFParagraph title = doc.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun tr = title.createRun();
            tr.setText("高考志愿填报方案");
            tr.setBold(true);
            tr.setFontSize(20);

            XWPFParagraph sub = doc.createParagraph();
            sub.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun sr = sub.createRun();
            sr.setText("BSUS 学生-高校对接志愿填报系统 生成");
            sr.setFontSize(10);
            sr.setColor("888888");

            // 考生信息
            paragraph(doc, "一、考生填报参数", 14, true);
            paragraph(doc, "方案名称：" + nvl(plan.getName()), 11, false);
            paragraph(doc, "高考省份：" + nvl(plan.getProvince()) + "    分数：" + nvl(plan.getScore())
                    + "    位次：" + nvl(plan.getRankNo()), 11, false);
            paragraph(doc, "选科：" + nvl(plan.getSubjects()), 11, false);
            paragraph(doc, "院校偏好：" + nvl(plan.getLevelPref()) + "    专业偏好：" + nvl(plan.getMajorPref())
                    + "    城市偏好：" + nvl(plan.getCityPref()), 11, false);

            // 风险评估
            paragraph(doc, "二、志愿风险评估", 14, true);
            if (risk != null) {
                paragraph(doc, "风险等级：" + nvl(risk.get("riskLevel"))
                        + "    冲刺 " + nvl(risk.get("rushCount")) + " 条 / 稳妥 " + nvl(risk.get("stableCount"))
                        + " 条 / 保底 " + nvl(risk.get("safeCount")) + " 条", 11, false);
                Object text = risk.get("riskText");
                if (text != null) {
                    for (String line : text.toString().split("\n")) {
                        paragraph(doc, "· " + line, 10, false);
                    }
                }
            } else {
                paragraph(doc, "（未生成风险报告）", 10, false);
            }

            // 志愿清单
            paragraph(doc, "三、志愿清单（共 " + items.size() + " 条）", 14, true);
            String[] headers = {"序号", "冲稳保", "院校", "专业", "省份", "层次", "近三年最低分", "最低位次"};
            int[] widths = {600, 700, 2600, 2000, 700, 700, 1500, 1200};
            XWPFTable table = doc.createTable(items.size() + 1, headers.length);
            table.setWidth("100%");
            XWPFTableRow head = table.getRow(0);
            for (int i = 0; i < headers.length; i++) {
                head.getCell(i).setText(headers[i]);
                head.getCell(i).getCTTc().addNewTcPr().addNewTcW().setW(java.math.BigInteger.valueOf(widths[i]));
            }
            for (int r = 0; r < items.size(); r++) {
                VolunteerItem item = items.get(r);
                XWPFTableRow row = table.getRow(r + 1);
                String[] cells = {
                        String.valueOf(r + 1),
                        nvl(item.getLevelTag()),
                        nvl(item.getCollegeName()),
                        nvl(item.getMajorName()),
                        nvl(item.getProvince()),
                        nvl(item.getLevel()),
                        nvl(item.getScoreHistory()),
                        nvl(item.getRankHistory())
                };
                for (int c = 0; c < cells.length; c++) {
                    row.getCell(c).setText(cells[c]);
                }
            }

            paragraph(doc, "", 10, false);
            paragraph(doc, "说明：本方案由系统按位次分档自动生成，仅供填报参考，最终填报请以各省考试院公布的计划和考生本人意愿为准。",
                    9, false);
            doc.write(out);
            return out.toByteArray();
        }
    }

    private void paragraph(XWPFDocument doc, String text, int size, boolean bold) {
        XWPFParagraph p = doc.createParagraph();
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setFontSize(size);
        run.setBold(bold);
        run.setFontFamily("微软雅黑");
    }

    private String nvl(Object o) {
        return o == null ? "-" : o.toString();
    }
}
