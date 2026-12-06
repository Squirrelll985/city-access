package com.campus.canteen.controller;

import com.campus.canteen.common.ApiException;
import com.campus.canteen.common.ApiResponse;
import com.campus.canteen.config.AuthInterceptor;
import com.campus.canteen.domain.CanteenOrder;
import com.campus.canteen.domain.Dish;
import com.campus.canteen.domain.User;
import com.campus.canteen.dto.PickupCompleteRequest;
import com.campus.canteen.dto.SoldOutRequest;
import com.campus.canteen.mapper.DishMapper;
import com.campus.canteen.mapper.StatsMapper;
import com.campus.canteen.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final OrderService orderService;
    private final DishMapper dishMapper;
    private final StatsMapper statsMapper;

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(HttpServletRequest request) {
        requireStaff(request);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("topDishes", statsMapper.topDishes());
        data.put("ordersLast7Days", statsMapper.ordersLast7Days());
        return ApiResponse.ok(data);
    }

    @PostMapping("/pickup/complete")
    public ApiResponse<CanteenOrder> completeByCode(HttpServletRequest request,
                                                    @Valid @RequestBody PickupCompleteRequest body) {
        requireStaff(request);
        return ApiResponse.ok(orderService.completeByPickupCode(body.getCode()));
    }

    @PutMapping("/dishes/{id}/sold-out")
    public ApiResponse<Void> soldOut(HttpServletRequest request,
                                     @PathVariable Long id,
                                     @RequestBody SoldOutRequest body) {
        requireStaff(request);
        Dish dish = dishMapper.findById(id);
        if (dish == null) {
            throw new ApiException(404, "菜品不存在");
        }
        dishMapper.updateStatus(id, body.isSoldOut() ? "SOLD_OUT" : "ON_SALE");
        return ApiResponse.ok();
    }

    @PutMapping("/dishes/{id}")
    public ApiResponse<Dish> updateDish(HttpServletRequest request,
                                        @PathVariable Long id,
                                        @RequestBody Dish body) {
        requireStaff(request);
        Dish existing = dishMapper.findById(id);
        if (existing == null) {
            throw new ApiException(404, "菜品不存在");
        }
        body.setId(id);
        if (body.getStatus() == null) {
            body.setStatus(existing.getStatus());
        }
        dishMapper.update(body);
        return ApiResponse.ok(dishMapper.findById(id));
    }

    @PostMapping("/dishes")
    public ApiResponse<Dish> createDish(HttpServletRequest request, @RequestBody Dish body) {
        requireStaff(request);
        if (body.getCategoryId() == null || body.getName() == null || body.getPrice() == null) {
            throw new ApiException(400, "分类、名称、价格为必填");
        }
        if (body.getStock() == null) {
            body.setStock(100);
        }
        if (body.getStatus() == null) {
            body.setStatus("ON_SALE");
        }
        dishMapper.insert(body);
        return ApiResponse.ok(dishMapper.findById(body.getId()));
    }

    @GetMapping("/dishes")
    public ApiResponse<List<Dish>> allDishes(HttpServletRequest request) {
        requireStaff(request);
        return ApiResponse.ok(dishMapper.findList(null));
    }

    private static User requireStaff(HttpServletRequest request) {
        User u = (User) request.getAttribute(AuthInterceptor.ATTR_USER);
        if (u == null || !"STAFF".equals(u.getRole())) {
            throw new ApiException(403, "需要食堂人员权限");
        }
        return u;
    }
}
