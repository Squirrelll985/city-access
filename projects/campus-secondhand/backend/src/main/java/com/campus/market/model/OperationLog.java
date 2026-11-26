package com.campus.market.model;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="operation_logs")
public class OperationLog {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private Long userId;
    @Column(length=40) private String username;
    @Column(nullable=false, length=80) private String action;
    @Column(length=400) private String detail;
    @Column(length=60) private String ip;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    public OperationLog() {}
    public OperationLog(Long userId,String username,String action,String detail,String ip){this.userId=userId;this.username=username;this.action=action;this.detail=detail;this.ip=ip;}
    public Long getId(){return id;} public Long getUserId(){return userId;} public String getUsername(){return username;}
    public String getAction(){return action;} public String getDetail(){return detail;} public String getIp(){return ip;} public LocalDateTime getCreatedAt(){return createdAt;}
}
