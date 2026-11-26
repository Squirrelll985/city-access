package com.lab.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 前端菜单节点：由后端按角色返回
 */
@Data
public class MenuVO {

    private Long id;

    /** 路由路径 */
    private String path;

    /** 路由名称 */
    private String name;

    /** 菜单标题 */
    private String title;

    /** Element Plus 图标名 */
    private String icon;

    /** 子菜单 */
    private List<MenuVO> children = new ArrayList<>();
}
