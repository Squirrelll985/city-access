package com.labsafety.qa.document.service;

import com.labsafety.qa.common.BizException;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class FileTextExtractor {

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final int MAX_TEXT_LENGTH = 2_000_000;

    public String extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "";
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw BizException.badRequest("上传文件不能超过20MB");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = extensionOf(filename);
        try {
            String text = switch (extension) {
                case "txt", "md", "markdown" -> new String(file.getBytes(), StandardCharsets.UTF_8);
                case "docx" -> extractDocx(file.getInputStream());
                default -> throw BizException.badRequest("仅支持 .md、.txt、.docx 文件");
            };
            text = text.replace("\u0000", "").replace("\r\n", "\n").replace('\r', '\n').trim();
            if (text.length() > MAX_TEXT_LENGTH) {
                throw BizException.badRequest("文档正文过长，请拆分后再上传");
            }
            return text;
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw BizException.badRequest("文件解析失败，请检查文件是否损坏");
        }
    }

    private String extractDocx(InputStream inputStream) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder builder = new StringBuilder();
            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String text = paragraph.getText();
                    if (text != null && !text.isBlank()) {
                        builder.append(text.trim()).append("\n\n");
                    }
                } else if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        StringBuilder line = new StringBuilder();
                        for (XWPFTableCell cell : row.getTableCells()) {
                            if (line.length() > 0) {
                                line.append(" | ");
                            }
                            line.append(cell.getText() == null ? "" : cell.getText().trim());
                        }
                        if (line.length() > 0) {
                            builder.append(line).append('\n');
                        }
                    }
                    builder.append('\n');
                }
            }
            return builder.toString();
        }
    }

    private String extensionOf(String filename) {
        int index = filename.lastIndexOf('.');
        return index < 0 ? "" : filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
