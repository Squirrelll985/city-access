package cn.orchard;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class OrchardController {
    private final JdbcTemplate db;
    public OrchardController(JdbcTemplate db) { this.db = db; }

    @GetMapping("/dashboard")
    public Map<String,Object> dashboard() {
        return Map.of(
            "orchardCount", one("SELECT COUNT(*) FROM orchard"),
            "treeCount", one("SELECT COALESCE(SUM(tree_count),0) FROM orchard"),
            "pendingQuestions", one("SELECT COUNT(*) FROM question WHERE status='待解答'"),
            "unreadAlerts", one("SELECT COUNT(*) FROM alert WHERE is_read=FALSE"),
            "orchards", list("SELECT * FROM orchard ORDER BY id"),
            "recentActivities", list("SELECT a.*,o.name AS orchard_name FROM activity a JOIN orchard o ON o.id=a.orchard_id ORDER BY a.activity_date DESC,a.id DESC LIMIT 6"),
            "recentObservations", list("SELECT v.*,o.name AS orchard_name FROM observation v JOIN orchard o ON o.id=v.orchard_id ORDER BY v.created_at DESC LIMIT 5"),
            "alerts", list("SELECT * FROM alert ORDER BY issued_at DESC LIMIT 5"),
            "cropDistribution", list("SELECT crop, SUM(area) AS area FROM orchard GROUP BY crop ORDER BY area DESC"),
            "activityDistribution", list("SELECT activity_type AS name, COUNT(*) AS activity_count FROM activity GROUP BY activity_type ORDER BY activity_count DESC")
        );
    }

    @GetMapping("/orchards") public List<Map<String,Object>> orchards(@RequestParam(required=false) String q) {
        if (q==null || q.isBlank()) return list("SELECT * FROM orchard ORDER BY id");
        String k="%"+q.trim()+"%";
        return db.queryForList("SELECT * FROM orchard WHERE name LIKE ? OR crop LIKE ? OR location LIKE ? ORDER BY id", k,k,k);
    }
    @PostMapping("/orchards") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> createOrchard(@RequestBody Map<String,Object> b) {
        String name=required(b,"name"), location=required(b,"location"), crop=required(b,"crop");
        double area=number(b,"area"); int trees=(int)number(b,"treeCount"); int year=(int)number(b,"plantedYear");
        if(area<=0 || trees<=0 || year<1900 || year>LocalDate.now().getYear()) throw bad("果园面积、株数或栽种年份不合法");
        db.update("INSERT INTO orchard(name,location,crop,area,tree_count,planted_year,status,note) VALUES(?,?,?,?,?,?,?,?)",name,location,crop,area,trees,year,b.getOrDefault("status","生长期"),b.getOrDefault("note",""));
        return db.queryForMap("SELECT * FROM orchard WHERE id=(SELECT MAX(id) FROM orchard)");
    }
    @GetMapping("/activities") public List<Map<String,Object>> activities(@RequestParam(required=false) Long orchardId) {
        String sql="SELECT a.*,o.name AS orchard_name FROM activity a JOIN orchard o ON o.id=a.orchard_id"+(orchardId==null?"":" WHERE a.orchard_id=?")+" ORDER BY a.activity_date DESC,a.id DESC";
        return orchardId==null?list(sql):db.queryForList(sql,orchardId);
    }
    @PostMapping("/activities") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> createActivity(@RequestBody Map<String,Object> b) {
        long orchardId=(long)number(b,"orchardId"); String type=required(b,"activityType"); LocalDate date=parseDate(b.get("activityDate"));
        if(db.queryForObject("SELECT COUNT(*) FROM orchard WHERE id=?",Integer.class,orchardId)==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"果园档案不存在");
        db.update("INSERT INTO activity(orchard_id,activity_type,activity_date,amount,operator_name,note) VALUES(?,?,?,?,?,?)",orchardId,type,Date.valueOf(date),b.getOrDefault("amount",""),b.getOrDefault("operatorName","果农"),b.getOrDefault("note",""));
        return db.queryForMap("SELECT a.*,o.name AS orchard_name FROM activity a JOIN orchard o ON o.id=a.orchard_id WHERE a.id=(SELECT MAX(id) FROM activity)");
    }
    @GetMapping("/observations") public List<Map<String,Object>> observations(){return list("SELECT v.*,o.name AS orchard_name FROM observation v JOIN orchard o ON o.id=v.orchard_id ORDER BY v.created_at DESC");}
    @PostMapping("/observations") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> createObservation(@RequestBody Map<String,Object> b){
        long orchardId=(long)number(b,"orchardId"); if(db.queryForObject("SELECT COUNT(*) FROM orchard WHERE id=?",Integer.class,orchardId)==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"果园档案不存在");
        String category=required(b,"category"),title=required(b,"title"),description=required(b,"description"),reporter=required(b,"reporter");
        db.update("INSERT INTO observation(orchard_id,category,title,description,image_url,reporter) VALUES(?,?,?,?,?,?)",orchardId,category,title,description,b.getOrDefault("imageUrl",""),reporter);
        return db.queryForMap("SELECT v.*,o.name AS orchard_name FROM observation v JOIN orchard o ON o.id=v.orchard_id WHERE v.id=(SELECT MAX(id) FROM observation)");
    }
    @GetMapping("/experts") public List<Map<String,Object>> experts(){return list("SELECT * FROM expert ORDER BY available DESC,id");}
    @GetMapping("/questions") public List<Map<String,Object>> questions(){return list("SELECT q.*,o.name AS orchard_name,e.name AS expert_name FROM question q LEFT JOIN orchard o ON o.id=q.orchard_id LEFT JOIN expert e ON e.id=q.expert_id ORDER BY q.created_at DESC");}
    @PostMapping("/questions") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> createQuestion(@RequestBody Map<String,Object> b){
        String title=required(b,"title"),category=required(b,"category"),body=required(b,"body"),author=required(b,"author");
        Long orchardId=b.get("orchardId")==null?null:(long)number(b,"orchardId");
        db.update("INSERT INTO question(orchard_id,title,category,body,image_url,author) VALUES(?,?,?,?,?,?)",orchardId,title,category,body,b.getOrDefault("imageUrl",""),author);
        return db.queryForMap("SELECT * FROM question WHERE id=(SELECT MAX(id) FROM question)");
    }
    @PostMapping("/questions/{id}/answer")
    public Map<String,Object> answer(@PathVariable long id,@RequestBody Map<String,Object> b){
        String answer=required(b,"answer"); long expertId=(long)number(b,"expertId");
        if(db.queryForObject("SELECT COUNT(*) FROM expert WHERE id=?",Integer.class,expertId)==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"专家不存在");
        int n=db.update("UPDATE question SET answer=?,expert_id=?,status='已解答',answered_at=CURRENT_TIMESTAMP WHERE id=?",answer,expertId,id);
        if(n==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"问题不存在");
        return db.queryForMap("SELECT * FROM question WHERE id=?",id);
    }
    @GetMapping("/questions/{id}/messages")
    public List<Map<String,Object>> messages(@PathVariable long id){return db.queryForList("SELECT * FROM message WHERE question_id=? ORDER BY created_at",id);}
    @PostMapping("/questions/{id}/messages") @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> message(@PathVariable long id,@RequestBody Map<String,Object> b){
        String sender=required(b,"sender"), body=required(b,"body");
        if(db.queryForObject("SELECT COUNT(*) FROM question WHERE id=?",Integer.class,id)==0) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"问题不存在");
        db.update("INSERT INTO message(question_id,sender,body,image_url) VALUES(?,?,?,?)",id,sender,body,b.getOrDefault("imageUrl",""));
        return db.queryForMap("SELECT * FROM message WHERE id=(SELECT MAX(id) FROM message)");
    }
    @PostMapping("/media")
    public Map<String,String> upload(@RequestParam("file") MultipartFile file){
        if(file.isEmpty()) throw bad("文件不能为空");
        String content=file.getContentType()==null?"":file.getContentType().toLowerCase();
        if(!(content.startsWith("image/")||content.startsWith("video/"))) throw bad("仅支持图片或视频文件");
        if(file.getSize()>8*1024*1024) throw bad("文件不能超过 8MB");
        try{
            Path dir=Path.of("uploads");Files.createDirectories(dir);
            String original=file.getOriginalFilename()==null?"media":file.getOriginalFilename();
            String ext=original.contains(".")?original.substring(original.lastIndexOf('.')):"";
            String name= UUID.randomUUID()+ext.replaceAll("[^A-Za-z0-9.]","");
            Files.copy(file.getInputStream(),dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            return Map.of("url","/uploads/"+name,"name",original,"contentType",content);
        }catch(Exception e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"文件保存失败");}
    }
    @GetMapping("/knowledge") public List<Map<String,Object>> knowledge(@RequestParam(required=false) String q){if(q==null||q.isBlank())return list("SELECT * FROM knowledge ORDER BY id");String k="%"+q.trim()+"%";return db.queryForList("SELECT * FROM knowledge WHERE title LIKE ? OR crop LIKE ? OR symptoms LIKE ? ORDER BY id",k,k,k);}
    @GetMapping("/alerts") public List<Map<String,Object>> alerts(){return list("SELECT * FROM alert ORDER BY issued_at DESC");}
    @PostMapping("/alerts/{id}/read") @ResponseStatus(HttpStatus.NO_CONTENT) public void readAlert(@PathVariable long id){if(db.update("UPDATE alert SET is_read=TRUE WHERE id=?",id)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"预警不存在");}
    @GetMapping("/news") public List<Map<String,Object>> news(){return list("SELECT * FROM news ORDER BY published_at DESC,id DESC");}
    @PostMapping("/admin/knowledge") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> addKnowledge(@RequestBody Map<String,Object>b){
        String title=required(b,"title"),category=required(b,"category"),crop=required(b,"crop"),symptoms=required(b,"symptoms"),management=required(b,"management");
        db.update("INSERT INTO knowledge(title,category,crop,symptoms,management,medicine,source) VALUES(?,?,?,?,?,?,?)",title,category,crop,symptoms,management,b.getOrDefault("medicine",""),b.getOrDefault("source",""));
        return db.queryForMap("SELECT * FROM knowledge WHERE id=(SELECT MAX(id) FROM knowledge)");
    }
    private List<Map<String,Object>> list(String sql){return db.queryForList(sql);}
    private long one(String sql){return db.queryForObject(sql,Long.class);}
    private String required(Map<String,Object>b,String key){Object v=b.get(key);if(v==null||v.toString().isBlank())throw bad("字段不能为空："+key);return v.toString().trim();}
    private double number(Map<String,Object>b,String key){try{return Double.parseDouble(required(b,key));}catch(NumberFormatException e){throw bad("字段必须为数字："+key);}}
    private LocalDate parseDate(Object v){try{return LocalDate.parse(String.valueOf(v));}catch(Exception e){throw bad("日期格式必须为 YYYY-MM-DD");}}
    private ResponseStatusException bad(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
