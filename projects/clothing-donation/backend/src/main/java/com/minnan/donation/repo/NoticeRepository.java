package com.minnan.donation.repo;

import com.minnan.donation.domain.Notice;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
  List<Notice> findAllByOrderByPublishTimeDesc();
}
