package com.minnan.donation.repo;

import com.minnan.donation.domain.AuditStatus;
import com.minnan.donation.domain.ClothingDonation;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClothingDonationRepository extends JpaRepository<ClothingDonation, Long> {

  boolean existsByRemarkContaining(String remark);

  long countByCreateTimeBetween(LocalDateTime start, LocalDateTime end);

  @Query("select d.clothingType, count(d) from ClothingDonation d group by d.clothingType")
  List<Object[]> countGroupByClothingType();
  @Query("select coalesce(sum(d.quantity), 0) from ClothingDonation d")
  Long sumAllQuantity();

  @Query("select coalesce(sum(d.quantity), 0) from ClothingDonation d where d.auditStatus = :status")
  Long sumQuantityByAuditStatus(AuditStatus status);

  @Query(
      "select case when trim(coalesce(d.clothingType, '')) = '' then '其他' else trim(d.clothingType) end, "
          + "coalesce(sum(d.quantity), 0) "
          + "from ClothingDonation d "
          + "group by case when trim(coalesce(d.clothingType, '')) = '' then '其他' else trim(d.clothingType) end")
  List<Object[]> sumQuantityGroupByClothingType();
  List<ClothingDonation> findByDonorUserIdOrderByCreateTimeDesc(Long donorUserId);

  List<ClothingDonation> findByAuditStatusOrderByCreateTimeDesc(AuditStatus status);

  @Query(
      "select d from ClothingDonation d where d.auditStatus = 'APPROVED' "
          + "and not exists (select 1 from DonationMatch m where m.donationId = d.id) "
          + "order by d.createTime desc")
  List<ClothingDonation> findApprovedUnmatched();
}
