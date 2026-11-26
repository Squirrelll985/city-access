package com.health.weight.model;
import javax.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="wm_user") public class Account {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=40) private String username;
 @Column(nullable=false,length=100) private String password;
 @Column(name="real_name",length=60) private String realName;
 private String phone; private String role="USER"; private Integer enabled=1;
 private Double height; private String sex; private Integer age; private Double targetWeight; private Double activityFactor=1.2; private Double bmr;
 @Column(name="avatar_path") private String avatarPath;
 @Column(name="created_at") private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public void setId(Long v){id=v;} public String getUsername(){return username;} public void setUsername(String v){username=v;} public String getPassword(){return password;} public void setPassword(String v){password=v;} public String getRealName(){return realName;} public void setRealName(String v){realName=v;} public String getPhone(){return phone;} public void setPhone(String v){phone=v;} public String getRole(){return role;} public void setRole(String v){role=v;} public Integer getEnabled(){return enabled;} public void setEnabled(Integer v){enabled=v;} public Double getHeight(){return height;} public void setHeight(Double v){height=v;} public String getSex(){return sex;} public void setSex(String v){sex=v;} public Integer getAge(){return age;} public void setAge(Integer v){age=v;} public Double getTargetWeight(){return targetWeight;} public void setTargetWeight(Double v){targetWeight=v;} public Double getActivityFactor(){return activityFactor;} public void setActivityFactor(Double v){activityFactor=v;} public Double getBmr(){return bmr;} public void setBmr(Double v){bmr=v;} public String getAvatarPath(){return avatarPath;} public void setAvatarPath(String v){avatarPath=v;} public LocalDateTime getCreatedAt(){return createdAt;}
}
