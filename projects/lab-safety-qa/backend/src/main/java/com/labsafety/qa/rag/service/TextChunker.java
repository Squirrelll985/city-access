package com.labsafety.qa.rag.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class TextChunker {

    private static final int TARGET_SIZE = 520;
    private static final int MAX_SIZE = 760;
    private static final int OVERLAP = 80;

    private static final Pattern HEADING = Pattern.compile(
            "^((第[一二三四五六七八九十百]+[章节部分])|([一二三四五六七八九十]+、)|(\\d+(\\.\\d+)*\\s+)).{0,60}$");

    public List<Chunk> split(String content, String docTitle) {
        String text = content == null ? "" : content.replace("\r\n", "\n").replace('\r', '\n').trim();
        text = text.replaceAll("(?m)^#{1,6}\\s*", "");
        if (text.isEmpty()) {
            return List.of();
        }
        List<String> paragraphs = new ArrayList<>();
        for (String block : text.split("\\n\\s*\\n")) {
            String trimmed = block.trim();
            if (!trimmed.isEmpty()) {
                paragraphs.add(trimmed);
            }
        }
        if (paragraphs.size() == 1 && paragraphs.get(0).length() > MAX_SIZE) {
            paragraphs = splitLongBlock(paragraphs.get(0));
        }
        List<Chunk> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        String section = docTitle == null ? "正文" : docTitle;
        String chunkSection = section;
        for (String paragraph : paragraphs) {
            String heading = headingOf(paragraph);
            if (heading != null) {
                section = heading;
            }
            if (current.length() > 0 && current.length() + paragraph.length() > MAX_SIZE) {
                result.add(new Chunk(result.size(), chunkSection, current.toString().trim()));
                current = new StringBuilder(tail(current.toString(), OVERLAP));
                if (!current.isEmpty()) {
                    current.append('\n');
                }
                chunkSection = section;
            }
            if (current.length() == 0) {
                chunkSection = section;
            }
            if (current.length() > 0) {
                current.append('\n');
            }
            current.append(paragraph);
            if (current.length() >= TARGET_SIZE && paragraph.length() < TARGET_SIZE / 2) {
                result.add(new Chunk(result.size(), chunkSection, current.toString().trim()));
                current = new StringBuilder(tail(current.toString(), OVERLAP));
                if (!current.isEmpty()) {
                    current.append('\n');
                }
                chunkSection = section;
            }
        }
        if (!current.isEmpty()) {
            String value = current.toString().trim();
            if (!value.isEmpty()) {
                result.add(new Chunk(result.size(), chunkSection, value));
            }
        }
        return result;
    }

    private List<String> splitLongBlock(String block) {
        List<String> parts = new ArrayList<>();
        String[] sentences = block.split("(?<=[。！？；!?;])");
        StringBuilder current = new StringBuilder();
        for (String sentence : sentences) {
            if (current.length() + sentence.length() > TARGET_SIZE && current.length() > 0) {
                parts.add(current.toString());
                current = new StringBuilder();
            }
            current.append(sentence);
        }
        if (!current.isEmpty()) {
            parts.add(current.toString());
        }
        return parts;
    }

    private String headingOf(String paragraph) {
        String firstLine = paragraph.split("\n", 2)[0].trim();
        if (firstLine.length() <= 42 && HEADING.matcher(firstLine).matches()) {
            return firstLine;
        }
        return null;
    }

    private String tail(String text, int size) {
        if (text.length() <= size) {
            return text;
        }
        String tail = text.substring(text.length() - size);
        int boundary = -1;
        String marks = "。！？；\n";
        for (int i = 0; i < tail.length(); i++) {
            if (marks.indexOf(tail.charAt(i)) >= 0) {
                boundary = i;
            }
        }
        if (boundary >= 0 && boundary < tail.length() - 1) {
            return tail.substring(boundary + 1).trim();
        }
        return tail.trim();
    }

    public record Chunk(int index, String sectionTitle, String text) {
    }
}
