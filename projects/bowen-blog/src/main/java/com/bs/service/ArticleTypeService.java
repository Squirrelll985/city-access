package com.bs.service;

import com.bs.entity.ArticleType;
import com.bs.entity.User;

import java.util.List;

/**
 * 文章类型业务接口。
 */
public interface ArticleTypeService {

    /** 查询某用户的全部类型 */
    List<ArticleType> listByUser(int userId);

    /** 按编号查询类型 */
    ArticleType findById(int id);

    /** 新增类型 */
    void add(ArticleType type, User owner);

    /** 修改类型名称 */
    void update(int typeId, String name, User owner);

    /** 删除类型，已被文章使用时禁止删除 */
    void delete(int typeId, User owner);
}
