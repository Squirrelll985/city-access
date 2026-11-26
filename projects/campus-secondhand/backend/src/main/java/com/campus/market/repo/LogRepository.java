package com.campus.market.repo;
import com.campus.market.model.OperationLog; import org.springframework.data.jpa.repository.JpaRepository;
public interface LogRepository extends JpaRepository<OperationLog,Long>{ }
