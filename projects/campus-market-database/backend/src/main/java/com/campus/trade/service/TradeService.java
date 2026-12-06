package com.campus.trade.service;

import com.campus.trade.dto.CreateItemRequest;
import com.campus.trade.dto.ItemResponse;
import com.campus.trade.dto.OrderDetailJoinResponse;
import com.campus.trade.dto.OrderResponse;
import com.campus.trade.dto.PurchaseRequest;
import com.campus.trade.dto.SoldWithBuyerResponse;
import com.campus.trade.dto.StatsResponse;
import com.campus.trade.dto.U001PurchaseCheckResponse;
import com.campus.trade.dto.UserResponse;
import com.campus.trade.dto.ViewSoldRow;
import com.campus.trade.entity.Item;
import com.campus.trade.entity.TradeOrder;
import com.campus.trade.entity.User;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.security.AuthUser;
import com.campus.trade.repository.ItemRepository;
import com.campus.trade.repository.TradeOrderRepository;
import com.campus.trade.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TradeService {

    public static final String CATEGORY_DAILY_GOODS = "DailyGoods";

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final TradeOrderRepository tradeOrderRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ItemImageService itemImageService;

    public TradeService(
            UserRepository userRepository,
            ItemRepository itemRepository,
            TradeOrderRepository tradeOrderRepository,
            JdbcTemplate jdbcTemplate,
            ItemImageService itemImageService) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.tradeOrderRepository = tradeOrderRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.itemImageService = itemImageService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(this::toUserResponse).toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse getItemById(String itemId) {
        Item item = itemRepository
                .findByIdWithSeller(itemId)
                .orElseThrow(() -> new BusinessException("商品不存在"));
        return toItemResponse(item);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listMyOrders(AuthUser auth) {
        if (auth.isAdmin()) {
            return listOrders();
        }
        return tradeOrderRepository.findOrdersForBuyer(auth.userId()).stream()
                .map(this::toOrderResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> listItems() {
        return itemRepository.findAllWithSellerOrderByItemId().stream().map(this::toItemResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders() {
        return tradeOrderRepository.findAllWithDetails().stream().map(this::toOrderResponse).toList();
    }

    @Transactional
    public ItemResponse createItem(CreateItemRequest req, AuthUser auth) {
        if (!auth.isAdmin() && !auth.isMerchant()) {
            throw new BusinessException("仅商家或管理员可发布商品");
        }
        String sellerId;
        if (auth.isMerchant()) {
            sellerId = auth.userId();
        } else if (req.sellerId() != null && !req.sellerId().isBlank()) {
            sellerId = req.sellerId();
        } else {
            throw new BusinessException("须指定卖家");
        }
        User seller =
                userRepository.findById(sellerId).orElseThrow(() -> new BusinessException("卖家不存在"));
        String id = req.itemId();
        if (id == null || id.isBlank()) {
            id = "i" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        }
        if (itemRepository.existsById(id)) {
            throw new BusinessException("商品编号已存在");
        }
        Item item = new Item();
        item.setItemId(id);
        item.setItemName(req.itemName());
        item.setCategory(req.category());
        item.setPrice(req.price());
        item.setStatus(0);
        item.setSeller(seller);
        itemRepository.save(item);
        return toItemResponse(item);
    }

    @Transactional
    public ItemResponse updateItemPrice(String itemId, BigDecimal newPrice, AuthUser auth) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("商品不存在"));
        assertCanManageItem(item, auth);
        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("价格必须大于 0");
        }
        item.setPrice(newPrice);
        itemRepository.save(item);
        return toItemResponse(item);
    }

    @Transactional
    public void deleteUnsoldItem(String itemId, AuthUser auth) {
        Item item = itemRepository.findById(itemId).orElseThrow(() -> new BusinessException("商品不存在"));
        assertCanManageItem(item, auth);
        if (item.getStatus() != 0) {
            throw new BusinessException("只能删除未售出商品");
        }
        if (tradeOrderRepository.existsByItemItemId(itemId)) {
            throw new BusinessException("该商品已有订单记录，不能删除");
        }
        itemImageService.purgeFiles(itemId);
        itemRepository.delete(item);
    }

    @Transactional
    public ItemResponse uploadItemImage(String itemId, MultipartFile file, AuthUser auth) {
        Item item = itemRepository
                .findByIdWithSeller(itemId)
                .orElseThrow(() -> new BusinessException("商品不存在"));
        assertCanManageItem(item, auth);
        return mapItem(itemImageService.uploadImage(itemId, file));
    }

    @Transactional
    public ItemResponse removeItemImage(String itemId, AuthUser auth) {
        Item item = itemRepository
                .findByIdWithSeller(itemId)
                .orElseThrow(() -> new BusinessException("商品不存在"));
        assertCanManageItem(item, auth);
        return mapItem(itemImageService.removeImage(itemId));
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> queryUnsold() {
        return itemRepository.findByStatusOrderByItemIdAsc(0).stream().map(this::toItemResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> queryPriceAbove(BigDecimal min) {
        return itemRepository.findByPriceGreaterThanOrderByPriceDesc(min).stream()
                .map(this::toItemResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> queryDailyGoods() {
        return itemRepository.findByCategoryOrderByItemIdAsc(CATEGORY_DAILY_GOODS).stream()
                .map(this::toItemResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> queryItemsBySeller(String sellerId) {
        return itemRepository.findBySellerUserIdOrderByItemIdAsc(sellerId).stream()
                .map(this::toItemResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SoldWithBuyerResponse> querySoldWithBuyerNames() {
        return tradeOrderRepository.findAllWithDetails().stream()
                .map(
                        o ->
                                new SoldWithBuyerResponse(
                                        o.getItem().getItemId(),
                                        o.getItem().getItemName(),
                                        o.getBuyer().getUserId(),
                                        o.getBuyer().getUserName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderDetailJoinResponse> queryOrderDetailsJoin() {
        return tradeOrderRepository.findAllWithDetails().stream()
                .map(o -> new OrderDetailJoinResponse(
                        o.getItem().getItemName(), o.getBuyer().getUserName(), o.getOrderDate()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<U001PurchaseCheckResponse> queryU001ItemsPurchaseStatus() {
        List<Item> u001Items = itemRepository.findBySellerUserIdOrderByItemIdAsc("u001");
        List<U001PurchaseCheckResponse> rows = new ArrayList<>();
        for (Item item : u001Items) {
            tradeOrderRepository.findAllWithDetails().stream()
                    .filter(o -> o.getItem().getItemId().equals(item.getItemId()))
                    .findFirst()
                    .ifPresentOrElse(
                            o -> rows.add(new U001PurchaseCheckResponse(
                                    item.getItemId(),
                                    item.getItemName(),
                                    true,
                                    o.getBuyer().getUserId(),
                                    o.getBuyer().getUserName(),
                                    o.getOrderDate())),
                            () -> rows.add(new U001PurchaseCheckResponse(
                                    item.getItemId(), item.getItemName(), false, null, null, null)));
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public StatsResponse aggregateStats() {
        long total = itemRepository.count();
        List<StatsResponse.CategoryCount> cats = itemRepository.countGroupedByCategory().stream()
                .map(a -> new StatsResponse.CategoryCount((String) a[0], ((Number) a[1]).longValue()))
                .toList();
        BigDecimal avg = itemRepository.averagePriceAll();
        List<Object[]> sellerRows = itemRepository.sellerItemCounts();
        if (sellerRows.isEmpty()) {
            return new StatsResponse(total, cats, avg, List.of());
        }
        long maxCount = sellerRows.stream().mapToLong(r -> ((Number) r[2]).longValue()).max().orElse(0);
        List<StatsResponse.TopSeller> tops = sellerRows.stream()
                .filter(r -> ((Number) r[2]).longValue() == maxCount)
                .map(r -> new StatsResponse.TopSeller(
                        (String) r[0], (String) r[1], ((Number) r[2]).longValue()))
                .sorted(Comparator.comparing(StatsResponse.TopSeller::userId))
                .toList();
        return new StatsResponse(total, cats, avg, tops);
    }

    @Transactional(readOnly = true)
    public List<ViewSoldRow> viewSoldItems() {
        return jdbcTemplate.query(
                "SELECT item_name, buyer_id FROM v_sold_items",
                (rs, rowNum) -> new ViewSoldRow(rs.getString("item_name"), rs.getString("buyer_id")));
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> viewUnsoldItems() {
        String sql =
                """
                SELECT v.item_id, v.item_name, v.category, v.price, v.status, v.image_url, v.seller_id, u.user_name
                FROM v_unsold_items v
                JOIN `user` u ON v.seller_id = u.user_id
                ORDER BY v.item_id
                """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) ->
                        new ItemResponse(
                                rs.getString("item_id"),
                                rs.getString("item_name"),
                                rs.getString("category"),
                                rs.getBigDecimal("price"),
                                rs.getInt("status"),
                                rs.getString("seller_id"),
                                rs.getString("user_name"),
                                rs.getString("image_url")));
    }

    /**
     * 购买：同一事务内插入订单并将商品 status 置为 1；对已售商品加行级锁后校验，避免重复购买。
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public OrderResponse purchase(PurchaseRequest req, AuthUser auth) {
        if (auth.isMerchant() && !auth.isAdmin()) {
            throw new BusinessException("商家账号请从商家后台管理货源，购买请使用普通用户账号登录");
        }
        String buyerId = auth.userId();
        if (auth.isAdmin() && req.buyerId() != null && !req.buyerId().isBlank()) {
            buyerId = req.buyerId();
        }
        Item item = itemRepository
                .findByIdForUpdate(req.itemId())
                .orElseThrow(() -> new BusinessException("商品不存在"));
        if (item.getStatus() != 0) {
            throw new BusinessException("已售商品不能再次购买");
        }
        if (tradeOrderRepository.existsByItemItemId(req.itemId())) {
            throw new BusinessException("该商品已有订单，数据不一致，请联系管理员");
        }
        User buyer = userRepository
                .findById(buyerId)
                .orElseThrow(() -> new BusinessException("买家用户不存在"));
        if (buyer.getUserId().equals(item.getSeller().getUserId())) {
            throw new BusinessException("不能购买自己发布的商品");
        }
        TradeOrder order = new TradeOrder();
        order.setOrderId("o" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
        order.setItem(item);
        order.setBuyer(buyer);
        order.setOrderDate(LocalDate.now());
        tradeOrderRepository.save(order);
        item.setStatus(1);
        itemRepository.save(item);
        return toOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrdersForSeller(String sellerId) {
        return tradeOrderRepository.findOrdersForSeller(sellerId).stream().map(this::toOrderResponse).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> merchantDashboard(String sellerId) {
        List<Item> mine = itemRepository.findBySellerUserIdOrderByItemIdAsc(sellerId);
        long listed = mine.size();
        long sold = mine.stream().filter(i -> i.getStatus() == 1).count();
        BigDecimal revenue =
                tradeOrderRepository.findOrdersForSeller(sellerId).stream()
                        .map(o -> o.getItem().getPrice())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        return Map.of(
                "listedCount", listed,
                "soldCount", sold,
                "unsoldCount", listed - sold,
                "salesRevenue", revenue);
    }

    @Transactional(readOnly = true)
    public ItemResponse mapItem(Item item) {
        return toItemResponse(item);
    }

    private void assertCanManageItem(Item item, AuthUser auth) {
        if (auth.isAdmin()) {
            return;
        }
        if (auth.isMerchant() && item.getSeller().getUserId().equals(auth.userId())) {
            return;
        }
        throw new BusinessException("只能管理自己发布的商品");
    }

    private UserResponse toUserResponse(User u) {
        String r = u.getRole() == null || u.getRole().isBlank() ? "USER" : u.getRole();
        return new UserResponse(u.getUserId(), u.getUserName(), u.getPhone(), r);
    }

    private ItemResponse toItemResponse(Item i) {
        return new ItemResponse(
                i.getItemId(),
                i.getItemName(),
                i.getCategory(),
                i.getPrice(),
                i.getStatus(),
                i.getSeller().getUserId(),
                i.getSeller().getUserName(),
                i.getImageUrl());
    }

    private OrderResponse toOrderResponse(TradeOrder o) {
        return new OrderResponse(
                o.getOrderId(),
                o.getItem().getItemId(),
                o.getItem().getItemName(),
                o.getItem().getPrice(),
                o.getItem().getSeller().getUserId(),
                o.getItem().getSeller().getUserName(),
                o.getBuyer().getUserId(),
                o.getBuyer().getUserName(),
                o.getOrderDate());
    }
}
