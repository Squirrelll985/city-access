package model;

/**
 * 自习室实体类
 */
public class StudyRoom {
    private int id;
    private String name;
    private String location;
    private String openTime;
    private String closeTime;
    private String status;
    private String createTime;
    private int totalSeats;
    private int freeSeats;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getOpenTime() { return openTime; }
    public void setOpenTime(String openTime) { this.openTime = openTime; }
    public String getCloseTime() { return closeTime; }
    public void setCloseTime(String closeTime) { this.closeTime = closeTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public int getTotalSeats() { return totalSeats; }
    public void setTotalSeats(int totalSeats) { this.totalSeats = totalSeats; }
    public int getFreeSeats() { return freeSeats; }
    public void setFreeSeats(int freeSeats) { this.freeSeats = freeSeats; }
}
