package com.blog.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 基于确定有限自动机（DFA）的敏感词过滤器，词库来自 classpath:sensitive-words.txt。
 */
@Component
public class SensitiveWordFilter {

    private static final Logger log = LoggerFactory.getLogger(SensitiveWordFilter.class);

    private final Node root = new Node();

    private int wordCount = 0;

    @PostConstruct
    public void init() {
        ClassPathResource resource = new ClassPathResource("sensitive-words.txt");
        if (!resource.exists()) {
            log.warn("未找到敏感词词库，过滤器将跳过检测");
            return;
        }
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String word = line.trim();
                if (word.isEmpty() || word.startsWith("#")) {
                    continue;
                }
                addWord(word);
                wordCount++;
            }
            log.info("敏感词库加载完成，共 {} 条", wordCount);
        } catch (Exception e) {
            log.error("敏感词库加载失败", e);
        }
    }

    private void addWord(String word) {
        Node node = root;
        for (char ch : word.toCharArray()) {
            node = node.children.computeIfAbsent(ch, k -> new Node());
        }
        node.end = true;
    }

    /**
     * 返回命中的第一个敏感词，未命中返回 null。
     */
    public String firstHit(String text) {
        if (text == null || text.isEmpty() || wordCount == 0) {
            return null;
        }
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            Node node = root;
            int j = i;
            while (j < chars.length) {
                node = node.children.get(chars[j]);
                if (node == null) {
                    break;
                }
                if (node.end) {
                    return new String(chars, i, j - i + 1);
                }
                j++;
            }
        }
        return null;
    }

    public boolean contains(String text) {
        return firstHit(text) != null;
    }

    /**
     * 将敏感词替换为等长的星号。
     */
    public String replace(String text) {
        if (text == null || text.isEmpty() || wordCount == 0) {
            return text;
        }
        StringBuilder result = new StringBuilder(text);
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            Node node = root;
            int j = i;
            int hitEnd = -1;
            while (j < chars.length) {
                node = node.children.get(chars[j]);
                if (node == null) {
                    break;
                }
                if (node.end) {
                    hitEnd = j;
                }
                j++;
            }
            if (hitEnd >= 0) {
                for (int k = i; k <= hitEnd; k++) {
                    result.setCharAt(k, '*');
                }
                i = hitEnd;
            }
        }
        return result.toString();
    }

    public int getWordCount() {
        return wordCount;
    }

    private static class Node {
        private final Map<Character, Node> children = new HashMap<>();
        private boolean end;
    }
}
