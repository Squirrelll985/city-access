package com.material.platform.service;

import com.material.platform.common.BusinessException;
import com.material.platform.entity.SysBackupRecord;
import com.material.platform.mapper.SysBackupRecordMapper;
import com.material.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BackupService {

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.username}")
    private String dbUser;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    @Value("${material.backup.dir}")
    private String backupDir;

    private final SysBackupRecordMapper backupRecordMapper;

    @Transactional(rollbackFor = Exception.class)
    public SysBackupRecord manualBackup() {
        try {
            Files.createDirectories(Paths.get(backupDir));
        } catch (Exception e) {
            throw new BusinessException("无法创建备份目录: " + e.getMessage());
        }
        String dbName = parseDbName(jdbcUrl);
        String fileName = "backup_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".sql";
        Path out = Paths.get(backupDir, fileName);
        List<String> cmd = new ArrayList<>();
        cmd.add("mysqldump");
        cmd.add("-h");
        cmd.add(parseHost(jdbcUrl));
        cmd.add("-P");
        cmd.add(parsePort(jdbcUrl));
        cmd.add("-u");
        cmd.add(dbUser);
        cmd.add("-p" + dbPassword);
        cmd.add("--default-character-set=utf8mb4");
        cmd.add(dbName);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectOutput(out.toFile());
        pb.redirectErrorStream(true);
        try {
            Process p = pb.start();
            int code = p.waitFor();
            if (code != 0) {
                String err = readStream(p.getInputStream());
                throw new BusinessException("mysqldump 退出码 " + code + (err.isEmpty() ? "" : ": " + err));
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("执行备份失败，请确认已安装 MySQL 客户端并将 mysqldump 加入 PATH: " + e.getMessage());
        }
        long size = 0;
        try {
            size = Files.size(out);
        } catch (Exception ignored) {
        }
        SysBackupRecord rec = new SysBackupRecord();
        rec.setBackupName(fileName);
        rec.setBackupPath(out.toAbsolutePath().toString());
        rec.setBackupTime(LocalDateTime.now());
        rec.setOperatorId(SecurityUtils.currentUserId());
        rec.setFileSize(size);
        rec.setRemark("mysqldump");
        backupRecordMapper.insert(rec);
        return rec;
    }

    private String readStream(java.io.InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, Charset.defaultCharset()))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private String parseDbName(String url) {
        int idx = url.lastIndexOf('/');
        int q = url.indexOf('?', idx);
        if (q < 0) {
            return url.substring(idx + 1);
        }
        return url.substring(idx + 1, q);
    }

    private String parseHost(String url) {
        // jdbc:mysql://localhost:3306/db
        try {
            String u = url.substring("jdbc:mysql://".length());
            int colon = u.indexOf(':');
            int slash = u.indexOf('/');
            if (colon > 0 && slash > colon) {
                return u.substring(0, colon);
            }
            if (slash > 0) {
                return u.substring(0, slash);
            }
        } catch (Exception ignored) {
        }
        return "localhost";
    }

    private String parsePort(String url) {
        try {
            String u = url.substring("jdbc:mysql://".length());
            int colon = u.indexOf(':');
            int slash = u.indexOf('/');
            if (colon > 0 && slash > colon) {
                return u.substring(colon + 1, slash);
            }
        } catch (Exception ignored) {
        }
        return "3306";
    }

    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<SysBackupRecord> page(int current, int size) {
        return backupRecordMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, size),
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysBackupRecord>()
                        .orderByDesc(SysBackupRecord::getBackupTime));
    }

    public Resource download(Long id) {
        SysBackupRecord r = backupRecordMapper.selectById(id);
        if (r == null) {
            throw new BusinessException("记录不存在");
        }
        File f = new File(r.getBackupPath());
        if (!f.exists()) {
            throw new BusinessException("文件不存在");
        }
        return new FileSystemResource(f);
    }
}
