package com.labsafety.qa.category.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CategoryNode {

    private Long id;
    private Long parentId;
    private String name;
    private String code;
    private String icon;
    private String coverUrl;
    private Integer sortNo;
    private Integer enabled;
    private long docCount;
    private List<CategoryNode> children = new ArrayList<>();
}
