package com.labsafety.qa.rag;

import com.labsafety.qa.rag.service.TextChunker;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker();

    @Test
    void shouldSplitMarkdownBySectionsAndDropHashMarkers() {
        String content = """
                # 危险化学品储存规范

                ## 一、分类管理

                危险化学品应按危险特性分类存放，氧化剂与还原剂必须隔离。

                ## 二、乙醚储存

                乙醚应储存在阴凉、通风的专用易燃液体柜中，远离火源、热源和氧化剂，容器保持密闭并接地。

                ## 三、应急处置

                发生泄漏时应疏散人员、切断火源并报告实验室安全员。
                """;
        List<TextChunker.Chunk> chunks = chunker.split(content, "危险化学品储存规范");
        assertFalse(chunks.isEmpty());
        assertTrue(chunks.stream().noneMatch(chunk -> chunk.text().contains("#")));
        assertEquals(0, chunks.get(0).index());
        assertTrue(chunks.stream().anyMatch(chunk -> chunk.text().contains("乙醚")));
        assertTrue(chunks.stream().allMatch(chunk -> chunk.text().length() <= 900));
    }

    @Test
    void shouldReturnEmptyForBlankContent() {
        assertTrue(chunker.split("   ", "空文档").isEmpty());
    }
}
