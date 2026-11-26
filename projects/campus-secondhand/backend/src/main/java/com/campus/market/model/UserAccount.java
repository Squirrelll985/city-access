package com.campus.market.model;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="users")
public class UserAccount {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=40) private String username;
    @Column(nullable=false) private String password;
    @Column(nullable=false, length=20) private String role="STUDENT";
    @Column(nullable=false, length=60) private String name;
    @Column(length=80) private String email;
    @Column(length=30) private String phone;
    @Column(length=40) private String studentNo;
    private String avatar;
    @Column(nullable=false) private Boolean enabled=true;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    public UserAccount() {}
    public Long getId(){return id;} public void setId(Long v){id=v;}
    public String getUsername(){return username;} public void setUsername(String v){username=v;}
    public String getPassword(){return password;} public void setPassword(String v){password=v;}
    public String getRole(){return role;} public void setRole(String v){role=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public String getStudentNo(){return studentNo;} public void setStudentNo(String v){studentNo=v;}
    public String getAvatar(){return avatar;} public void setAvatar(String v){avatar=v;}
    public Boolean getEnabled(){return enabled;} public void setEnabled(Boolean v){enabled=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}
