package com.campus.market.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name="market_orders")
public class MarketOrder {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=32) private String orderNo;
    @Column(nullable=false) private Long productId;
    @Column(nullable=false) private Long buyerId;
    @Column(nullable=false) private Long sellerId;
    @Column(nullable=false, precision=10, scale=2) private BigDecimal amount;
    @Column(nullable=false, length=20) private String status="PENDING";
    @Column(length=300) private String message;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    public MarketOrder() {}
    public Long getId(){return id;} public void setId(Long v){id=v;}
    public String getOrderNo(){return orderNo;} public void setOrderNo(String v){orderNo=v;}
    public Long getProductId(){return productId;} public void setProductId(Long v){productId=v;}
    public Long getBuyerId(){return buyerId;} public void setBuyerId(Long v){buyerId=v;}
    public Long getSellerId(){return sellerId;} public void setSellerId(Long v){sellerId=v;}
    public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getMessage(){return message;} public void setMessage(String v){message=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}
