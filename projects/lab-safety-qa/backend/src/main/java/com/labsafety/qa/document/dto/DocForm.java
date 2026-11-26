package com.labsafety.qa.document.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class DocForm {

    @NotNull(message = "请选择文档分类")
    private Long categoryId;

    @NotBlank(message = "请输入文档标题")
    @Size(max = 120, message = "文档标题不能超过120个字")
    private String title;

    @Size(max = 300, message = "文档摘要不能超过300个字")
    private String summary;

    private String content;

    private MultipartFile file;
}
