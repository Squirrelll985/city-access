package com.campus.trade.repository;

import com.campus.trade.entity.TradeOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TradeOrderRepository extends JpaRepository<TradeOrder, String> {

    boolean existsByItemItemId(String itemId);

    @Query(
            """
            select o from TradeOrder o
            join fetch o.item i
            join fetch o.buyer b
            join fetch i.seller s
            order by o.orderDate desc, o.orderId asc
            """)
    List<TradeOrder> findAllWithDetails();

    @Query(
            """
            select o from TradeOrder o
            join fetch o.item i
            join fetch o.buyer b
            where i.seller.userId = :sellerId
            order by o.orderDate desc
            """)
    List<TradeOrder> findByItemSellerUserId(String sellerId);

    @Query(
            """
            select o from TradeOrder o
            join fetch o.item i
            join fetch o.buyer b
            join fetch i.seller s
            where s.userId = :sellerId
            order by o.orderDate desc, o.orderId asc
            """)
    List<TradeOrder> findOrdersForSeller(@Param("sellerId") String sellerId);

    @Query(
            """
            select o from TradeOrder o
            join fetch o.item i
            join fetch o.buyer b
            join fetch i.seller s
            where b.userId = :buyerId
            order by o.orderDate desc, o.orderId asc
            """)
    List<TradeOrder> findOrdersForBuyer(@Param("buyerId") String buyerId);
}
