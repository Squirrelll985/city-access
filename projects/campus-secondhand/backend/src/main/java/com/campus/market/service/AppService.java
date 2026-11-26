package com.campus.market.service;
import com.campus.market.model.*; import com.campus.market.repo.*; import org.springframework.stereotype.Service; import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; import java.time.LocalDateTime; import java.util.*;
@Service public class AppService {
 public final UserRepository users; public final ProductRepository products; public final OrderRepository orders; public final LogRepository logs; public final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
 public AppService(UserRepository u,ProductRepository p,OrderRepository o,LogRepository l){users=u;products=p;orders=o;logs=l;}
 public UserAccount user(Long id){return users.findById(id).orElseThrow(()->new RuntimeException("用户不存在"));}
 public void log(UserAccount u,String a,String d){logs.save(new OperationLog(u==null?null:u.getId(),u==null?null:u.getUsername(),a,d,"web"));}
 public Map<String,Object> safeUser(UserAccount u){Map<String,Object> m=new LinkedHashMap<>();m.put("id",u.getId());m.put("username",u.getUsername());m.put("name",u.getName());m.put("role",u.getRole());m.put("email",u.getEmail());m.put("phone",u.getPhone());m.put("studentNo",u.getStudentNo());m.put("avatar",u.getAvatar());m.put("enabled",u.getEnabled());return m;}
 public Map<String,Object> result(Object d){Map<String,Object> m=new LinkedHashMap<>();m.put("code",0);m.put("message","ok");m.put("data",d);return m;}
}
