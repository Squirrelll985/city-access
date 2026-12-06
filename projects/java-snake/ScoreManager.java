import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * ScoreManager.java
 * 排行榜管理类
 * 负责分数记录的增删查排序和本地文件持久化
 */
public class ScoreManager {
    private static final String FILE_PATH = "snake_rank.txt";
    private List<ScoreRecord> scores;

    public ScoreManager() {
        scores = new ArrayList<>();
        loadFromFile();
    }

    /**
     * 添加新分数记录
     * @param name 玩家姓名
     * @param score 得分
     */
    public void addScore(String name, int score) {
        scores.add(new ScoreRecord(name, score, System.currentTimeMillis()));
        // 按分数降序排序
        Collections.sort(scores, (a, b) -> b.score - a.score);
        // 只保留前100条记录
        if (scores.size() > 100) {
            scores = scores.subList(0, 100);
        }
        saveToFile();
    }

    /**
     * 获取前N名记录
     * @param n 数量
     * @return 排序后的记录列表
     */
    public List<ScoreRecord> getTopN(int n) {
        if (scores.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(scores.subList(0, Math.min(n, scores.size())));
    }

    /**
     * 获取全部记录
     */
    public List<ScoreRecord> getAllScores() {
        return new ArrayList<>(scores);
    }

    /**
     * 保存到本地文件
     */
    private void saveToFile() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_PATH))) {
            for (ScoreRecord record : scores) {
                writer.println(record.toFileString());
            }
        } catch (IOException e) {
            System.err.println("保存排行榜失败: " + e.getMessage());
        }
    }

    /**
     * 从本地文件加载
     */
    private void loadFromFile() {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    try {
                        String name = parts[0];
                        int score = Integer.parseInt(parts[1]);
                        long time = parts.length >= 3 ? Long.parseLong(parts[2]) : 0;
                        scores.add(new ScoreRecord(name, score, time));
                    } catch (NumberFormatException e) {
                        System.err.println("解析记录失败: " + line);
                    }
                }
            }
            // 加载后排序
            Collections.sort(scores, (a, b) -> b.score - a.score);
        } catch (IOException e) {
            System.err.println("加载排行榜失败: " + e.getMessage());
        }
    }

    /**
     * 内部类：分数记录
     */
    public static class ScoreRecord {
        public String name;
        public int score;
        public long timestamp;

        public ScoreRecord(String name, int score, long timestamp) {
            this.name = name;
            this.score = score;
            this.timestamp = timestamp;
        }

        public String toFileString() {
            return name + "," + score + "," + timestamp;
        }

        @Override
        public String toString() {
            return name + " " + score + "分";
        }
    }
}
