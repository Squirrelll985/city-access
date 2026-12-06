package com.minnan.donation.repo;

import com.minnan.donation.domain.DestinationRecord;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DestinationRecordRepository extends JpaRepository<DestinationRecord, Long> {
  List<DestinationRecord> findByDonationIdOrderByRecordTimeAsc(Long donationId);

  @Query(
      value =
          "SELECT DATE_FORMAT(record_time, '%Y-%m') AS ym, COUNT(*) AS c FROM destination_record "
              + "WHERE record_time >= ?1 GROUP BY ym ORDER BY ym",
      nativeQuery = true)
  List<Object[]> countGroupedByMonthSince(LocalDateTime since);
}
