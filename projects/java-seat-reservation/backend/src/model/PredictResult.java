package model;

/**
 * AI 预测结果实体类
 */
public class PredictResult {
    private String roomName;
    private int totalSeats;
    private int predictCount;
    private double predictRate;
    private String crowdLevel;
    private String suggestion;

    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public int getTotalSeats() { return totalSeats; }
    public void setTotalSeats(int totalSeats) { this.totalSeats = totalSeats; }
    public int getPredictCount() { return predictCount; }
    public void setPredictCount(int predictCount) { this.predictCount = predictCount; }
    public double getPredictRate() { return predictRate; }
    public void setPredictRate(double predictRate) { this.predictRate = predictRate; }
    public String getCrowdLevel() { return crowdLevel; }
    public void setCrowdLevel(String crowdLevel) { this.crowdLevel = crowdLevel; }
    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
}
