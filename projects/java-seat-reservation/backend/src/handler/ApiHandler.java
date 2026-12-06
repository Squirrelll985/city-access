package handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import service.*;
import util.HttpUtil;
import util.JsonUtil;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * API 路由处理器
 * 统一分发所有 HTTP 请求到对应服务
 */
public class ApiHandler implements HttpHandler {

    private final UserService userService = new UserService();
    private final StudyRoomService roomService = new StudyRoomService();
    private final SeatService seatService = new SeatService();
    private final ReservationService reservationService = new ReservationService();
    private final StatisticsService statisticsService = new StatisticsService();
    private final AiPredictService aiPredictService = new AiPredictService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        HttpUtil.setCorsHeaders(exchange);

        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        String query = exchange.getRequestURI().getQuery();
        Map<String, String> params = HttpUtil.parseQuery(query);

        try {
            route(exchange, path, method, params);
        } catch (RuntimeException e) {
            HttpUtil.sendError(exchange, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            HttpUtil.sendError(exchange, "服务器内部错误: " + e.getMessage());
        }
    }

    /** 路由分发 */
    private void route(HttpExchange exchange, String path, String method, Map<String, String> params) throws Exception {
        String body = "POST".equals(method) ? HttpUtil.readBody(exchange) : "";

        // ========== 认证接口 ==========
        if ("POST".equals(method) && "/api/register".equals(path)) {
            String username = JsonUtil.getString(body, "username");
            String password = JsonUtil.getString(body, "password");
            String name = JsonUtil.getString(body, "name");
            String phone = JsonUtil.getString(body, "phone");
            HttpUtil.sendSuccess(exchange, userService.register(username, password, name, phone));
            return;
        }
        if ("POST".equals(method) && "/api/login".equals(path)) {
            String username = JsonUtil.getString(body, "username");
            String password = JsonUtil.getString(body, "password");
            String role = JsonUtil.getString(body, "role");
            HttpUtil.sendSuccess(exchange, userService.login(username, password, role));
            return;
        }

        // ========== 学生端接口 ==========
        if ("GET".equals(method) && "/api/rooms".equals(path)) {
            HttpUtil.sendSuccess(exchange, roomService.listOpenRooms());
            return;
        }
        if ("GET".equals(method) && path.matches("/api/rooms/\\d+/seats")) {
            int roomId = Integer.parseInt(getSegment(path, 2));
            String date = decode(params.get("date"));
            String startTime = decode(params.get("startTime"));
            String endTime = decode(params.get("endTime"));
            HttpUtil.sendSuccess(exchange, seatService.listSeatsWithStatus(roomId, date, startTime, endTime));
            return;
        }
        if ("POST".equals(method) && "/api/reservations".equals(path)) {
            int userId = JsonUtil.getInt(body, "userId");
            int roomId = JsonUtil.getInt(body, "roomId");
            int seatId = JsonUtil.getInt(body, "seatId");
            String date = JsonUtil.getString(body, "reserveDate");
            String startTime = JsonUtil.getString(body, "startTime");
            String endTime = JsonUtil.getString(body, "endTime");
            reservationService.createReservation(userId, roomId, seatId, date, startTime, endTime);
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("GET".equals(method) && "/api/my-reservations".equals(path)) {
            int userId = Integer.parseInt(params.getOrDefault("userId", "0"));
            HttpUtil.sendSuccess(exchange, reservationService.listByUser(userId));
            return;
        }
        if ("POST".equals(method) && path.matches("/api/reservations/\\d+/cancel")) {
            int id = Integer.parseInt(getSegment(path, 2));
            int userId = JsonUtil.getInt(body, "userId");
            reservationService.cancelReservation(id, userId);
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("GET".equals(method) && "/api/profile".equals(path)) {
            int userId = Integer.parseInt(params.getOrDefault("userId", "0"));
            HttpUtil.sendSuccess(exchange, userService.getProfile(userId));
            return;
        }
        if ("POST".equals(method) && "/api/profile/update".equals(path)) {
            int userId = JsonUtil.getInt(body, "userId");
            String name = JsonUtil.getString(body, "name");
            String phone = JsonUtil.getString(body, "phone");
            userService.updateProfile(userId, name, phone);
            HttpUtil.sendSuccess(exchange);
            return;
        }

        // ========== 管理员端接口 ==========
        if ("GET".equals(method) && "/api/admin/rooms".equals(path)) {
            HttpUtil.sendSuccess(exchange, roomService.listAllRooms());
            return;
        }
        if ("POST".equals(method) && "/api/admin/rooms/add".equals(path)) {
            roomService.addRoom(
                    JsonUtil.getString(body, "name"),
                    JsonUtil.getString(body, "location"),
                    JsonUtil.getString(body, "openTime"),
                    JsonUtil.getString(body, "closeTime"),
                    JsonUtil.getString(body, "status"));
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("POST".equals(method) && "/api/admin/rooms/update".equals(path)) {
            roomService.updateRoom(
                    JsonUtil.getInt(body, "id"),
                    JsonUtil.getString(body, "name"),
                    JsonUtil.getString(body, "location"),
                    JsonUtil.getString(body, "openTime"),
                    JsonUtil.getString(body, "closeTime"),
                    JsonUtil.getString(body, "status"));
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("POST".equals(method) && "/api/admin/rooms/delete".equals(path)) {
            roomService.deleteRoom(JsonUtil.getInt(body, "id"));
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("GET".equals(method) && "/api/admin/seats".equals(path)) {
            int roomId = Integer.parseInt(params.getOrDefault("roomId", "0"));
            HttpUtil.sendSuccess(exchange, seatService.listSeats(roomId));
            return;
        }
        if ("POST".equals(method) && "/api/admin/seats/add".equals(path)) {
            seatService.addSeat(
                    JsonUtil.getInt(body, "roomId"),
                    JsonUtil.getString(body, "seatNo"),
                    JsonUtil.getString(body, "status"));
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("POST".equals(method) && "/api/admin/seats/update".equals(path)) {
            seatService.updateSeat(
                    JsonUtil.getInt(body, "id"),
                    JsonUtil.getString(body, "seatNo"),
                    JsonUtil.getString(body, "status"));
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("POST".equals(method) && "/api/admin/seats/delete".equals(path)) {
            seatService.deleteSeat(JsonUtil.getInt(body, "id"));
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("GET".equals(method) && "/api/admin/reservations".equals(path)) {
            HttpUtil.sendSuccess(exchange, reservationService.listAll());
            return;
        }
        if ("POST".equals(method) && path.matches("/api/admin/reservations/\\d+/cancel")) {
            int id = Integer.parseInt(getSegment(path, 3));
            reservationService.adminCancelReservation(id);
            HttpUtil.sendSuccess(exchange);
            return;
        }
        if ("GET".equals(method) && "/api/admin/statistics".equals(path)) {
            HttpUtil.sendSuccess(exchange, statisticsService.getStatistics());
            return;
        }
        if ("POST".equals(method) && "/api/admin/ai-predict".equals(path)) {
            String date = JsonUtil.getString(body, "date");
            String startTime = JsonUtil.getString(body, "startTime");
            String endTime = JsonUtil.getString(body, "endTime");
            HttpUtil.sendSuccess(exchange, aiPredictService.predict(date, startTime, endTime));
            return;
        }

        HttpUtil.sendError(exchange, "接口不存在: " + method + " " + path);
    }

    /** 获取路径段，/api/rooms/1/seats 中 index=2 返回 "1" */
    private String getSegment(String path, int index) {
        String[] parts = path.split("/");
        int count = 0;
        for (String p : parts) {
            if (!p.isEmpty()) {
                if (count == index) return p;
                count++;
            }
        }
        return "0";
    }

    private String decode(String s) {
        if (s == null) return null;
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }
}
