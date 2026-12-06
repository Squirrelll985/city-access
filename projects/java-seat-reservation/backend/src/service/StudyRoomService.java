package service;

import dao.StudyRoomDao;
import model.StudyRoom;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 自习室服务层
 */
public class StudyRoomService {

    private final StudyRoomDao roomDao = new StudyRoomDao();

    /** 学生端：查询开放自习室列表 */
    public List<Map<String, Object>> listOpenRooms() throws SQLException {
        return toMapList(roomDao.findAllOpen());
    }

    /** 管理员端：查询所有自习室 */
    public List<Map<String, Object>> listAllRooms() throws SQLException {
        return toMapList(roomDao.findAll());
    }

    /** 新增自习室 */
    public void addRoom(String name, String location, String openTime, String closeTime, String status) throws SQLException {
        StudyRoom room = new StudyRoom();
        room.setName(name);
        room.setLocation(location);
        room.setOpenTime(openTime);
        room.setCloseTime(closeTime);
        room.setStatus(status != null ? status : "OPEN");
        if (!roomDao.insert(room)) throw new RuntimeException("新增自习室失败");
    }

    /** 更新自习室 */
    public void updateRoom(int id, String name, String location, String openTime, String closeTime, String status) throws SQLException {
        StudyRoom room = new StudyRoom();
        room.setId(id);
        room.setName(name);
        room.setLocation(location);
        room.setOpenTime(openTime);
        room.setCloseTime(closeTime);
        room.setStatus(status);
        if (!roomDao.update(room)) throw new RuntimeException("更新自习室失败");
    }

    /** 删除自习室 */
    public void deleteRoom(int id) throws SQLException {
        if (!roomDao.delete(id)) throw new RuntimeException("删除自习室失败");
    }

    private List<Map<String, Object>> toMapList(List<StudyRoom> rooms) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (StudyRoom r : rooms) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("name", r.getName());
            m.put("location", r.getLocation());
            m.put("openTime", r.getOpenTime());
            m.put("closeTime", r.getCloseTime());
            m.put("status", r.getStatus());
            m.put("totalSeats", r.getTotalSeats());
            m.put("freeSeats", r.getFreeSeats());
            list.add(m);
        }
        return list;
    }
}
