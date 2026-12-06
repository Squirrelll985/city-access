package com.campus.trade.web;

import com.campus.trade.dto.CreateItemRequest;
import com.campus.trade.dto.PurchaseRequest;
import com.campus.trade.security.AuthInterceptor;
import com.campus.trade.security.AuthUser;
import com.campus.trade.service.TradeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TradeApiController {

    private final TradeService tradeService;

    public TradeApiController(TradeService tradeService) {
        this.tradeService = tradeService;
    }

    @GetMapping("/users")
    public ResponseEntity<?> users() {
        return ResponseEntity.ok(tradeService.listUsers());
    }

    @GetMapping("/items")
    public ResponseEntity<?> items() {
        return ResponseEntity.ok(tradeService.listItems());
    }

    @GetMapping("/items/{itemId}")
    public ResponseEntity<?> itemDetail(@PathVariable String itemId) {
        return ResponseEntity.ok(tradeService.getItemById(itemId));
    }

    @GetMapping("/orders/my")
    public ResponseEntity<?> myOrders(HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.listMyOrders(auth));
    }

    @GetMapping("/orders")
    public ResponseEntity<?> orders(HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        if (!auth.isAdmin()) {
            return ResponseEntity.status(403).body(Map.of("error", "仅管理员可查看全站订单"));
        }
        return ResponseEntity.ok(tradeService.listOrders());
    }

    @PostMapping("/items")
    public ResponseEntity<?> createItem(@Valid @RequestBody CreateItemRequest body, HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.createItem(body, auth));
    }

    @PatchMapping("/items/{itemId}/price")
    public ResponseEntity<?> updatePrice(
            @PathVariable String itemId,
            @RequestParam BigDecimal value,
            HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.updateItemPrice(itemId, value, auth));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<?> deleteUnsold(@PathVariable String itemId, HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        tradeService.deleteUnsoldItem(itemId, auth);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/query/unsold")
    public ResponseEntity<?> qUnsold() {
        return ResponseEntity.ok(tradeService.queryUnsold());
    }

    @GetMapping("/query/price-above")
    public ResponseEntity<?> qPriceAbove(@RequestParam(defaultValue = "30") BigDecimal min) {
        return ResponseEntity.ok(tradeService.queryPriceAbove(min));
    }

    @GetMapping("/query/daily-goods")
    public ResponseEntity<?> qDaily() {
        return ResponseEntity.ok(tradeService.queryDailyGoods());
    }

    @GetMapping("/query/seller/{sellerId}/items")
    public ResponseEntity<?> qSeller(@PathVariable String sellerId) {
        return ResponseEntity.ok(tradeService.queryItemsBySeller(sellerId));
    }

    @GetMapping("/join/sold-with-buyer")
    public ResponseEntity<?> jSoldBuyer() {
        return ResponseEntity.ok(tradeService.querySoldWithBuyerNames());
    }

    @GetMapping("/join/order-details")
    public ResponseEntity<?> jOrderDetails() {
        return ResponseEntity.ok(tradeService.queryOrderDetailsJoin());
    }

    @GetMapping("/join/u001-sold-check")
    public ResponseEntity<?> jU001() {
        return ResponseEntity.ok(tradeService.queryU001ItemsPurchaseStatus());
    }

    @GetMapping("/stats/summary")
    public ResponseEntity<?> stats() {
        return ResponseEntity.ok(tradeService.aggregateStats());
    }

    @GetMapping("/views/sold")
    public ResponseEntity<?> viewSold() {
        return ResponseEntity.ok(tradeService.viewSoldItems());
    }

    @GetMapping("/views/unsold")
    public ResponseEntity<?> viewUnsold() {
        return ResponseEntity.ok(tradeService.viewUnsoldItems());
    }

    @PostMapping("/purchase")
    public ResponseEntity<?> purchase(@Valid @RequestBody PurchaseRequest body, HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.purchase(body, auth));
    }
}
