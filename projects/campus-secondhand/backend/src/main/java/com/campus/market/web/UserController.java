package com.campus.market.web;
import com.campus.market.model.*; import com.campus.market.repo.*; import com.campus.market.service.AppService; import org.springframework.web.bind.annotation.*; import javax.servlet.http.*; import java.util.*;
@RestController @RequestMapping("/api/users") public class UserController extends BaseController {final UserRepository users;final AppService app; public UserController(UserRepository u,AppService a){users=u;app=a;}
 @GetMapping("/me") public Object me2(HttpServletRequest r){return ok(app.safeUser(me(r)));}
 @PutMapping("/me") public Object update(@RequestBody Map<String,String>b,HttpServletRequest r){UserAccount u=me(r);if(b.containsKey("name"))u.setName(b.get("name"));if(b.containsKey("email"))u.setEmail(b.get("email"));if(b.containsKey("phone"))u.setPhone(b.get("phone"));if(b.containsKey("avatar"))u.setAvatar(b.get("avatar"));users.save(u);app.log(u,"PROFILE_UPDATE","更新个人资料");return ok(app.safeUser(u));}
 @GetMapping public Object list(HttpServletRequest r){admin(me(r));List<Map<String,Object>> out=new ArrayList<>();for(UserAccount u:users.findAll())out.add(app.safeUser(u));return ok(out);}
 @PutMapping("/{id}/status") public Object status(@PathVariable Long id,@RequestBody Map<String,Object>b,HttpServletRequest r){UserAccount a=me(r);admin(a);UserAccount u=app.user(id);u.setEnabled(Boolean.valueOf(String.valueOf(b.get("enabled"))));users.save(u);app.log(a,"USER_STATUS","更新用户状态");return ok(app.safeUser(u));}
}
