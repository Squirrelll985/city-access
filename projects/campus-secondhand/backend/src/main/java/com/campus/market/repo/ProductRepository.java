package com.campus.market.repo;
import com.campus.market.model.Product; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface ProductRepository extends JpaRepository<Product,Long>{ List<Product> findBySellerIdOrderByCreatedAtDesc(Long id); List<Product> findByStatusOrderByCreatedAtDesc(String status); }
