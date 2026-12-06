package com.minnan.donation.repo;

import com.minnan.donation.domain.SysSetting;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SysSettingRepository extends JpaRepository<SysSetting, Long> {
  Optional<SysSetting> findBySettingKey(String settingKey);
}
