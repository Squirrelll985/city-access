package com.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文件上传返回：{ url, name }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadVO {

    /** 可直接访问的相对地址，如 /upload/2026/11/xxx.png */
    private String url;

    /** 原始文件名 */
    private String name;
}
