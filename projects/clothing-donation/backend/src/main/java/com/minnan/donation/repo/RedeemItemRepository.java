package com.minnan.donation.repo;

import com.minnan.donation.domain.RedeemItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RedeemItemRepository extends JpaRepository<RedeemItem, Long> {

  List<RedeemItem> findByEnabledTrueOrderBySortOrderAscIdAsc();
}
