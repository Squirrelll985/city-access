package com.minnan.donation.repo;

import com.minnan.donation.domain.AuditStatus;
import com.minnan.donation.domain.RecipientDemand;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RecipientDemandRepository extends JpaRepository<RecipientDemand, Long> {
  List<RecipientDemand> findByRecipientUserIdOrderByCreateTimeDesc(Long recipientId);

  List<RecipientDemand> findByAuditStatusOrderByCreateTimeDesc(AuditStatus status);

  @Query(
      "select r from RecipientDemand r where r.auditStatus = 'APPROVED' "
          + "order by r.createTime desc")
  List<RecipientDemand> findApprovedForMatching();

  @Query(
      "select count(r) from RecipientDemand r where r.auditStatus = 'APPROVED' "
          + "and not exists (select 1 from DonationMatch m where m.demandId = r.id)")
  long countApprovedUnmatchedDemands();
}
