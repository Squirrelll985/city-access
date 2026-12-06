package com.college.share.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PostSaveRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题最长 200 字")
    private String title;
    @NotBlank(message = "正文不能为空")
    @Size(max = 20000, message = "正文过长")
    private String content;
    @Size(max = 255, message = "标签过长")
    private String tags;
    private Long activityId;
}
