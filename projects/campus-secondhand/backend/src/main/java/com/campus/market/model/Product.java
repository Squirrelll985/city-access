package com.campus.market.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name="products")
public class Product {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=100) private String title;
    @Column(nullable=false, length=30) private String category;
    @Column(nullable=false, length=2000) private String description;
    @Column(nullable=false, precision=10, scale=2) private BigDecimal price;
    @Column(precision=10, scale=2) private BigDecimal originalPrice;
    @Column(nullable=false, length=20) private String conditionLevel="良好";
    private String imageUrl;
    @Column(nullable=false, length=20) private String status="PENDING";
    @Column(nullable=false) private Long sellerId;
    @Column(length=300) private String reviewReason;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    public Product() {}
    public Long getId(){return id;} public void setId(Long v){id=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getCategory(){return category;} public void setCategory(String v){category=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal v){price=v;}
    public BigDecimal getOriginalPrice(){return originalPrice;} public void setOriginalPrice(BigDecimal v){originalPrice=v;}
    public String getConditionLevel(){return conditionLevel;} public void setConditionLevel(String v){conditionLevel=v;}
    public String getImageUrl(){return imageUrl;} public void setImageUrl(String v){imageUrl=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public Long getSellerId(){return sellerId;} public void setSellerId(Long v){sellerId=v;}
    public String getReviewReason(){return reviewReason;} public void setReviewReason(String v){reviewReason=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}
