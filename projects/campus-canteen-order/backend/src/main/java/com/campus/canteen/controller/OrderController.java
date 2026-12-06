package com.campus.canteen.controller;

import com.campus.canteen.common.ApiResponse;
import com.campus.canteen.config.AuthInterceptor;
import com.campus.canteen.domain.CanteenOrder;
import com.campus.canteen.domain.User;
import com.campus.canteen.dto.OrderCreateRequest;
import com.campus.canteen.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ApiResponse<CanteenOrder> create(HttpServletRequest request,
                                              @Valid @RequestBody OrderCreateRequest body) {
        User u = (User) request.getAttribute(AuthInterceptor.ATTR_USER);
        return ApiResponse.ok(orderService.create(u.getId(), body));
    }

    @GetMapping
    public ApiResponse<List<CanteenOrder>> list(HttpServletRequest request) {
        User u = (User) request.getAttribute(AuthInterceptor.ATTR_USER);
        return ApiResponse.ok(orderService.listMine(u.getId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<CanteenOrder> detail(HttpServletRequest request, @PathVariable Long id) {
        User u = (User) request.getAttribute(AuthInterceptor.ATTR_USER);
        return ApiResponse.ok(orderService.getForUser(u.getId(), id));
    }

    @PostMapping("/{id}/pay")
    public ApiResponse<CanteenOrder> pay(HttpServletRequest request, @PathVariable Long id) {
        User u = (User) request.getAttribute(AuthInterceptor.ATTR_USER);
        return ApiResponse.ok(orderService.pay(u.getId(), id));
    }
}
