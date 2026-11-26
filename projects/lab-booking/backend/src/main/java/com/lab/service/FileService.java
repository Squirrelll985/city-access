package com.lab.service;

import com.lab.vo.UploadVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传服务
 */
public interface FileService {

    /** 上传图片，保存到工作目录 upload/yyyy/MM/uuid.ext */
    UploadVO upload(MultipartFile file);
}
