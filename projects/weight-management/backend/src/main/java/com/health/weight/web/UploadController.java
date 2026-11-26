package com.health.weight.web;

import com.health.weight.model.Account;
import com.health.weight.repo.AccountRepository;
import com.health.weight.service.WeightService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;
import java.security.Principal;
import java.util.*;

/** 图片/附件上传与下载接口，文件名采用随机 UUID，避免路径穿越和重名覆盖。 */
@RestController @RequestMapping("/api/files")
public class UploadController extends BaseController {
    private final AccountRepository users; private final WeightService service;
    @Value("${app.upload-dir:./uploads}") private String uploadDir;
    public UploadController(AccountRepository u, WeightService s){users=u;service=s;}
    @PostMapping("/upload") public Object upload(@RequestParam("file") MultipartFile file, Principal p) throws Exception {
        Account a=current(p,users);
        if(file==null||file.isEmpty()||file.getSize()>8L*1024*1024) throw new ApiException("文件不能为空且不得超过 8MB");
        String original=Paths.get(Optional.ofNullable(file.getOriginalFilename()).orElse("file")).getFileName().toString();
        String ext=""; int dot=original.lastIndexOf('.'); if(dot>=0) ext=original.substring(dot).toLowerCase(Locale.ROOT);
        if(!Arrays.asList(".png",".jpg",".jpeg",".gif",".webp",".pdf",".doc",".docx",".xls",".xlsx").contains(ext)) throw new ApiException("不支持该文件类型");
        String stored=UUID.randomUUID().toString().replace("-","")+ext; Path root=Paths.get(uploadDir).toAbsolutePath().normalize(); Files.createDirectories(root); Files.copy(file.getInputStream(),root.resolve(stored),StandardCopyOption.REPLACE_EXISTING);
        if(ext.matches("\\.png|\\.jpg|\\.jpeg|\\.gif|\\.webp")){a.setAvatarPath("/api/files/"+stored);users.save(a);}
        service.log(service.logs,a,"UPLOAD","FILE",stored,"上传文件："+original);
        Map<String,Object> out=new LinkedHashMap<>();out.put("name",stored);out.put("originalName",original);out.put("size",file.getSize());out.put("url","/api/files/"+stored);return ok(out);
    }
    @GetMapping("/{name:.+}") public ResponseEntity<Resource> download(@PathVariable String name) throws Exception {
        if(!name.matches("[a-fA-F0-9]{32}\\.(png|jpg|jpeg|gif|webp|pdf|doc|docx|xls|xlsx)")) throw new ApiException("文件名无效");
        Path root=Paths.get(uploadDir).toAbsolutePath().normalize(), path=root.resolve(name).normalize();
        if(!path.startsWith(root)||!Files.exists(path)) throw new ApiException(404,"文件不存在");
        String type=Files.probeContentType(path); Resource resource=new FileSystemResource(path);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type==null?MediaType.APPLICATION_OCTET_STREAM_VALUE:type)).header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\""+name+"\"").body(resource);
    }
}
