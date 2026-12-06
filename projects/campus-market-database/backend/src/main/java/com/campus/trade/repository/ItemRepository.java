package com.campus.trade.repository;

import com.campus.trade.entity.Item;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, String> {

    @Query("select i from Item i join fetch i.seller order by i.itemId asc")
    List<Item> findAllWithSellerOrderByItemId();

    @Query("select i from Item i join fetch i.seller where i.itemId = :id")
    Optional<Item> findByIdWithSeller(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.itemId = :id")
    Optional<Item> findByIdForUpdate(@Param("id") String id);

    List<Item> findByStatusOrderByItemIdAsc(int status);

    List<Item> findByPriceGreaterThanOrderByPriceDesc(BigDecimal min);

    List<Item> findByCategoryOrderByItemIdAsc(String category);

    List<Item> findBySellerUserIdOrderByItemIdAsc(String sellerId);

    long countByCategory(String category);

    @Query("select i.category, count(i) from Item i group by i.category order by i.category asc")
    List<Object[]> countGroupedByCategory();

    @Query("select coalesce(avg(i.price), 0) from Item i")
    java.math.BigDecimal averagePriceAll();

    @Query(
            """
            select s.userId, s.userName, count(i)
            from Item i join i.seller s
            group by s.userId, s.userName
            order by count(i) desc
            """)
    List<Object[]> sellerItemCounts();
}
