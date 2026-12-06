package service;

import dao.ReservationDao;
import dao.SeatDao;
import dao.StudyRoomDao;
import model.PredictResult;
import model.StudyRoom;
import util.JsonUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.*;

/**
 * AI 预测服务层
 * 支持 DeepSeek API 调用，失败时降级为本地规则预测
 */
public class AiPredictService {

    private final StudyRoomDao roomDao = new StudyRoomDao();
    private final SeatDao seatDao = new SeatDao();
    private final ReservationDao reservationDao = new ReservationDao();

    /** 执行 AI 预测 */
    public List<Map<String, Object>> predict(String date, String startTime, String endTime) throws SQLException {
        List<StudyRoom> rooms = roomDao.findAll();
        List<PredictResult> results = new ArrayList<>();

        String start = startTime.length() == 5 ? startTime + ":00" : startTime;
        String end = endTime.length() == 5 ? endTime + ":00" : endTime;

        for (StudyRoom room : rooms) {
            int totalSeats = seatDao.countNormalByRoom(room.getId());
            int historyCount = reservationDao.countSimilarTimeSlot(room.getId(), start, end);
            int predictCount = Math.min(totalSeats, (int) Math.round(historyCount * 0.3 + totalSeats * 0.1));
            double rate = totalSeats > 0 ? (double) predictCount / totalSeats * 100 : 0;

            PredictResult pr = new PredictResult();
            pr.setRoomName(room.getName());
            pr.setTotalSeats(totalSeats);
            pr.setPredictCount(predictCount);
            pr.setPredictRate(Math.round(rate * 10) / 10.0);
            pr.setCrowdLevel(getCrowdLevel(rate));
            pr.setSuggestion(buildLocalSuggestion(room.getName(), rate, predictCount, totalSeats));
            results.add(pr);
        }

        String apiKey = System.getenv("DEEPSEEK_API_KEY");
        String globalAiSummary = null;
        if (apiKey != null && !apiKey.isBlank()) {
            try {
                globalAiSummary = callDeepSeek(apiKey, date, startTime, endTime, results);
            } catch (Exception e) {
                System.out.println("DeepSeek API 调用失败，使用本地预测: " + e.getMessage());
            }
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (PredictResult pr : results) {
            Map<String, Object> m = new HashMap<>();
            m.put("roomName", pr.getRoomName());
            m.put("totalSeats", pr.getTotalSeats());
            m.put("predictCount", pr.getPredictCount());
            m.put("predictRate", pr.getPredictRate());
            m.put("crowdLevel", pr.getCrowdLevel());
            String suggestion = pr.getSuggestion();
            if (globalAiSummary != null && !globalAiSummary.isBlank()) {
                suggestion = "【AI分析】" + globalAiSummary + "\n" + suggestion;
            }
            m.put("suggestion", suggestion);
            list.add(m);
        }
        return list;
    }

    /** 根据占用率判断拥挤等级 */
    private String getCrowdLevel(double rate) {
        if (rate >= 80) return "拥挤";
        if (rate >= 50) return "适中";
        return "空闲";
    }

    /** 本地规则生成建议文字 */
    private String buildLocalSuggestion(String roomName, double rate, int predictCount, int totalSeats) {
        String level = getCrowdLevel(rate);
        return String.format("【本地预测】%s 在目标时段预计预约 %d/%d 个座位，占用率 %.1f%%，拥挤程度：%s。%s",
                roomName, predictCount, totalSeats, rate, level,
                rate >= 80 ? "建议尽早预约或选择其他自习室。" :
                rate >= 50 ? "座位相对充足，建议提前选座。" :
                "座位充裕，可灵活安排学习时间。");
    }

    /** 调用 DeepSeek API 生成分析 */
    private String callDeepSeek(String apiKey, String date, String startTime, String endTime, List<PredictResult> results) throws Exception {
        StringBuilder dataDesc = new StringBuilder();
        dataDesc.append("预测日期: ").append(date).append(", 时段: ").append(startTime).append("-").append(endTime).append("\n");
        for (PredictResult pr : results) {
            dataDesc.append(String.format("- %s: 总座位%d, 预测预约%d, 占用率%.1f%%, 等级%s\n",
                    pr.getRoomName(), pr.getTotalSeats(), pr.getPredictCount(), pr.getPredictRate(), pr.getCrowdLevel()));
        }

        String prompt = "你是校园自习室预约系统的数据分析助手。根据以下历史预约数据和预测结果，" +
                "为每个自习室给出简洁的中文建议（每个自习室一句话，总共不超过200字）：\n" + dataDesc;

        String requestBody = "{\"model\":\"deepseek-chat\",\"messages\":[{\"role\":\"user\",\"content\":" +
                JsonUtil.toJson(prompt) + "}],\"max_tokens\":500}";

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.deepseek.com/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("API 返回状态码: " + response.statusCode());
        }

        String body = response.body();
        int contentIdx = body.indexOf("\"content\"");
        if (contentIdx < 0) return null;
        int start = body.indexOf("\"", contentIdx + 10) + 1;
        int end = body.indexOf("\"", start);
        if (start > 0 && end > start) {
            return body.substring(start, end).replace("\\n", "\n");
        }
        return null;
    }
}
