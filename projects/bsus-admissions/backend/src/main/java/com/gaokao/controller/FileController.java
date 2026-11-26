package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.R;
import com.gaokao.entity.SysFile;
import com.gaokao.mapper.SysFileMapper;
import com.gaokao.security.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文件资源管理（Banner、宿舍图片、招生简章等）
 */
@RestController
@RequestMapping("/api/file")
@RequireRole("ADMIN")
@RequiredArgsConstructor
public class FileController {

    private final SysFileMapper fileMapper;

    @GetMapping("/page")
    public R<IPage<SysFile>> page(@RequestParam(defaultValue = "1") long current,
                                  @RequestParam(defaultValue = "12") long size,
                                  @RequestParam(required = false) String fileType) {
        var wrapper = Wrappers.<SysFile>lambdaQuery().orderByDesc(SysFile::getId);
        if (StringUtils.hasText(fileType)) {
            wrapper.eq(SysFile::getFileType, fileType);
        }
        return R.ok(fileMapper.selectPage(new Page<>(current, size), wrapper));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        fileMapper.deleteById(id);
        return R.ok("记录已删除（磁盘文件保留）", null);
    }
}
