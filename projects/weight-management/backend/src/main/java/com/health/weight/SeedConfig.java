package com.health.weight;
import com.health.weight.model.*; import com.health.weight.repo.*; import org.springframework.boot.CommandLineRunner; import org.springframework.context.annotation.*; import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
@Configuration public class SeedConfig {
 @Bean CommandLineRunner seed(AccountRepository users, FoodRepository foods, ExerciseRepository exercises, WeightRepository weights, BCryptPasswordEncoder enc){ return args -> {
  if(!users.findByUsername("admin").isPresent()){Account a=new Account();a.setUsername("admin");a.setPassword(enc.encode(System.getenv("DEMO_ACCOUNT_PASSWORD")));a.setRealName("系统管理员");a.setRole("ADMIN");a.setEnabled(1);a.setActivityFactor(1.2);users.save(a);}
  if(!users.findByUsername("user").isPresent()){Account a=new Account();a.setUsername("user");a.setPassword(enc.encode("user123"));a.setRealName("轻盈用户");a.setRole("USER");a.setEnabled(1);a.setHeight(168.0);a.setSex("女");a.setAge(24);a.setTargetWeight(55.0);a.setActivityFactor(1.375);users.save(a);}
  if(foods.count()==0){String[][] rows={{"燕麦粥","68","2.4","12","1.4","谷物"},{"鸡胸肉","133","24","0","4.7","蛋白质"},{"西兰花","34","2.8","6.6","0.4","蔬菜"},{"香蕉","93","1.1","22.8","0.2","水果"},{"糙米饭","111","2.6","23","0.9","主食"}}; for(String[] r:rows){Food f=new Food();f.setName(r[0]);f.setCalories(Double.valueOf(r[1]));f.setProtein(Double.valueOf(r[2]));f.setCarbs(Double.valueOf(r[3]));f.setFat(Double.valueOf(r[4]));f.setCategory(r[5]);foods.save(f);}}
  if(exercises.count()==0){String[][] rows={{"快走","6.0","有氧运动"},{"慢跑","9.0","有氧运动"},{"瑜伽","4.0","柔韧训练"},{"骑行","8.0","有氧运动"},{"力量训练","7.0","力量训练"}}; for(String[] r:rows){Exercise e=new Exercise();e.setName(r[0]);e.setCaloriesPerMinute(Double.valueOf(r[1]));e.setCategory(r[2]);exercises.save(e);}}
 }; }
}
