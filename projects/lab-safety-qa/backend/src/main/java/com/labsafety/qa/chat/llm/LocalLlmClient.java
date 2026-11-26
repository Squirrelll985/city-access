package com.labsafety.qa.chat.llm;

import com.labsafety.qa.rag.service.RetrievalService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

@Component
public class LocalLlmClient implements LlmClient {

    private static final Set<String> STOP_WORDS = Set.of("如何", "怎么", "什么", "哪些", "是否", "可以", "应该", "需要",
            "请问", "一下", "有关", "关于", "以及", "进行", "要求", "规定", "流程");

    @Override
    public LlmResult stream(LlmRequest request, Consumer<String> onDelta) {
        String answer = compose(request);
        int index = 0;
        while (index < answer.length()) {
            int end = Math.min(answer.length(), index + 8);
            String delta = answer.substring(index, end);
            onDelta.accept(delta);
            index = end;
            try {
                Thread.sleep(10);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return new LlmResult(answer, "local-safety-composer");
    }

    private String compose(LlmRequest request) {
        String question = request.question() == null ? "" : request.question().trim();
        List<RetrievalService.RetrievedChunk> allSources = request.sources() == null ? List.of() : request.sources();
        List<WebResult> webResults = request.webResults() == null ? List.of() : request.webResults();
        double topScore = allSources.isEmpty() ? 0 : allSources.get(0).score();
        double cutoff = Math.max(0.12, topScore * 0.58);
        List<IndexedSource> sources = new ArrayList<>();
        for (int i = 0; i < allSources.size() && sources.size() < 3; i++) {
            if (allSources.get(i).score() >= cutoff) {
                sources.add(new IndexedSource(i + 1, allSources.get(i)));
            }
        }
        if (sources.isEmpty() && !allSources.isEmpty()) {
            sources.add(new IndexedSource(1, allSources.get(0)));
        }

        StringBuilder answer = new StringBuilder();
        if (isEmergency(question)) {
            answer.append("如正在发生紧急情况，请先确保人员安全、立即撤离并拨打119/120，同时报告实验室安全员和学校保卫部门。")
                    .append("以下为知识库中的规范要点，不能替代现场应急处置。\n\n");
        }
        if (sources.isEmpty() && webResults.isEmpty()) {
            answer.append("现有知识库未检索到与“").append(question).append("”直接相关的条款。")
                    .append("建议补充实验室安全制度、危化品安全手册或设备操作规程后再咨询，或直接联系实验室安全员确认。")
                    .append("涉及危险化学品、高压设备或人员伤害时，请勿凭经验操作。");
            return answer.toString();
        }
        answer.append("根据");
        if (!sources.isEmpty()) {
            answer.append("《").append(sources.get(0).source().docTitle()).append("》");
            if (sources.size() > 1) {
                answer.append("等本地知识库资料");
            }
        } else {
            answer.append("联网检索资料");
        }
        answer.append("，针对该问题可参考以下要点：\n");

        List<Point> points = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (IndexedSource source : sources) {
            List<String> sentences = selectSentences(source.source().content(), question, 2);
            for (String sentence : sentences) {
                String cleaned = cleanPoint(sentence, source.source().docTitle());
                String normalized = cleaned.replaceAll("\\s+", "");
                if (normalized.length() < 12 || !seen.add(normalized)) {
                    continue;
                }
                points.add(new Point(cleaned, source.number()));
                if (points.size() >= 3) {
                    break;
                }
            }
            if (points.size() >= 3) {
                break;
            }
        }
        if (points.isEmpty()) {
            for (IndexedSource source : sources.subList(0, Math.min(2, sources.size()))) {
                String text = cleanPoint(source.source().content(), source.source().docTitle());
                if (text.length() > 170) {
                    text = text.substring(0, 170) + "...";
                }
                points.add(new Point(text, source.number()));
            }
        }
        int number = 1;
        Set<Integer> usedSources = new HashSet<>();
        for (Point point : points) {
            answer.append("（").append(number++).append("）").append(point.text());
            if (!point.text().matches(".*[。！？；]$")) {
                answer.append("。");
            }
            answer.append("[").append(point.sourceIndex()).append("]\n");
            usedSources.add(point.sourceIndex());
        }
        if (!webResults.isEmpty()) {
            answer.append("\n联网检索补充：");
            int webNumber = 1;
            for (WebResult result : webResults) {
                answer.append("据“").append(result.title()).append("”，")
                        .append(trim(result.snippet(), 120)).append("[网").append(webNumber++).append("]。");
            }
            answer.append("\n");
        }
        answer.append("\n依据说明：");
        for (IndexedSource source : sources) {
            if (!usedSources.contains(source.number())) {
                continue;
            }
            answer.append("[").append(source.number()).append("]《").append(source.source().docTitle()).append("》");
            if (source.source().sectionTitle() != null && !source.source().sectionTitle().isBlank()
                    && !source.source().sectionTitle().equals(source.source().docTitle())) {
                answer.append("“").append(source.source().sectionTitle()).append("”");
            }
            answer.append("；");
        }
        answer.append("\n具体操作以学校正式发布的制度、现场安全员指令和化学品安全技术说明书（SDS）为准。");
        return answer.toString();
    }

    private List<String> selectSentences(String content, String question, int limit) {
        String plain = content.replaceAll("(?m)^#{1,6}\\s*", "").replace("\n", " ");
        String[] raw = plain.split("(?<=[。！？；])");
        List<ScoredSentence> scored = new ArrayList<>();
        for (String sentence : raw) {
            String value = sentence.trim();
            if (value.length() < 12) {
                continue;
            }
            scored.add(new ScoredSentence(value, score(value, question)));
        }
        scored.sort(Comparator.comparingDouble(ScoredSentence::score).reversed());
        List<String> result = new ArrayList<>();
        for (ScoredSentence item : scored) {
            if (item.score() <= 0 && !result.isEmpty()) {
                break;
            }
            if (trim(item.text(), 200).length() >= 12) {
                result.add(trim(item.text(), 220));
            }
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    private String cleanPoint(String value, String docTitle) {
        String text = value == null ? "" : value.trim();
        text = text.replaceFirst("^#{1,6}\\s*", "");
        if (docTitle != null && !docTitle.isBlank() && text.startsWith(docTitle)) {
            text = text.substring(docTitle.length()).trim();
        }
        text = text.replaceFirst("^[一二三四五六七八九十]+、[\\p{IsHan}A-Za-z0-9（）()]{2,18}\\s+", "");
        text = text.replaceFirst("^第[一二三四五六七八九十百]+[章节][\\p{IsHan}A-Za-z0-9（）()]{0,18}\\s+", "");
        return text.trim();
    }

    private double score(String sentence, String question) {
        double score = 0;
        for (String feature : features(question)) {
            if (sentence.contains(feature)) {
                score += feature.length();
            }
        }
        return score;
    }

    private List<String> features(String text) {
        List<String> features = new ArrayList<>();
        String normalized = text.replaceAll("[^\\p{IsHan}a-zA-Z0-9]", " ");
        for (String token : normalized.split("\\s+")) {
            if (token.length() < 2) {
                continue;
            }
            for (int i = 0; i < token.length() - 1; i++) {
                String feature = token.substring(i, i + 2);
                if (!STOP_WORDS.contains(feature)) {
                    features.add(feature);
                }
            }
        }
        return features;
    }

    private boolean isEmergency(String question) {
        return question.matches(".*(泄漏|起火|火灾|爆炸|中毒|窒息|触电|灼伤|受伤|急救|应急|事故).*");
    }

    private String trim(String text, int max) {
        if (text == null) {
            return "";
        }
        String value = text.replaceAll("\\s+", " ").trim();
        return value.length() <= max ? value : value.substring(0, max) + "...";
    }

    private record IndexedSource(int number, RetrievalService.RetrievedChunk source) {
    }

    private record Point(String text, int sourceIndex) {
    }

    private record ScoredSentence(String text, double score) {
    }
}
