package com.campus.market.repo;
import com.campus.market.model.MarketOrder; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface OrderRepository extends JpaRepository<MarketOrder,Long>{ List<MarketOrder> findByBuyerIdOrSellerIdOrderByCreatedAtDesc(Long buyer,Long seller); }
