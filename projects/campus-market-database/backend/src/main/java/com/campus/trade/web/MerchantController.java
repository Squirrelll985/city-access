package com.campus.trade.web;

import com.campus.trade.dto.ItemResponse;
import com.campus.trade.dto.OrderResponse;
import com.campus.trade.security.AuthInterceptor;
import com.campus.trade.security.AuthUser;
import com.campus.trade.service.TradeService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/merchant")
public class MerchantController {

    private final TradeService tradeService;

    public MerchantController(TradeService tradeService) {
        this.tradeService = tradeService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard(
            HttpServletRequest request, @RequestParam(required = false) String sellerId) {
        String sid = resolveSellerId(request, sellerId);
        return ResponseEntity.ok(tradeService.merchantDashboard(sid));
    }

    @GetMapping("/my-items")
    public ResponseEntity<List<ItemResponse>> myItems(
            HttpServletRequest request, @RequestParam(required = false) String sellerId) {
        String sid = resolveSellerId(request, sellerId);
        return ResponseEntity.ok(tradeService.queryItemsBySeller(sid));
    }

    @GetMapping("/my-sales")
    public ResponseEntity<List<OrderResponse>> mySales(
            HttpServletRequest request, @RequestParam(required = false) String sellerId) {
        String sid = resolveSellerId(request, sellerId);
        return ResponseEntity.ok(tradeService.listOrdersForSeller(sid));
    }

    @PostMapping(value = "/items/{itemId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ItemResponse> uploadItemImage(
            HttpServletRequest request, @PathVariable String itemId, @RequestParam("file") MultipartFile file) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.uploadItemImage(itemId, file, auth));
    }

    @DeleteMapping("/items/{itemId}/image")
    public ResponseEntity<ItemResponse> removeItemImage(HttpServletRequest request, @PathVariable String itemId) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        return ResponseEntity.ok(tradeService.removeItemImage(itemId, auth));
    }

    private String resolveSellerId(HttpServletRequest request, String sellerIdParam) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        if (auth.isAdmin() && sellerIdParam != null && !sellerIdParam.isBlank()) {
            return sellerIdParam;
        }
        return auth.userId();
    }
}
