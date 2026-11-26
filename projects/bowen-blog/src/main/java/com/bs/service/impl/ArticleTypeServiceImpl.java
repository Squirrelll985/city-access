package com.bs.service.impl;

import com.bs.dao.ArticleDao;
import com.bs.dao.ArticleTypeDao;
import com.bs.dao.impl.ArticleDaoImpl;
import com.bs.dao.impl.ArticleTypeDaoImpl;
import com.bs.entity.ArticleType;
import com.bs.entity.User;
import com.bs.service.ArticleTypeService;
import com.bs.service.ServiceException;
import com.bs.util.DateUtil;
import com.bs.util.WebUtil;

import java.util.List;

/**
 * 文章类型业务实现。
 */
public class ArticleTypeServiceImpl implements ArticleTypeService {

    private final ArticleTypeDao articleTypeDao = new ArticleTypeDaoImpl();
    private final ArticleDao articleDao = new ArticleDaoImpl();

    @Override
    public List<ArticleType> listByUser(int userId) {
        return articleTypeDao.findByUserId(userId);
    }

    @Override
    public ArticleType findById(int id) {
        return articleTypeDao.findById(id);
    }

    @Override
    public void add(ArticleType type, User owner) {
        if (owner == null) {
            throw new ServiceException("请先登录");
        }
        String name = validateName(type.getName());
        if (articleTypeDao.findByUserIdAndName(owner.getId(), name) != null) {
            throw new ServiceException("该类型名称已存在，请更换");
        }
        type.setName(name);
        type.setUserId(owner.getId());
        type.setCreateDate(DateUtil.now());
        articleTypeDao.insert(type);
    }

    @Override
    public void update(int typeId, String name, User owner) {
        ArticleType existing = articleTypeDao.findById(typeId);
        if (existing == null) {
            throw new ServiceException("文章类型不存在");
        }
        if (!existing.getUserId().equals(owner.getId())) {
            throw new ServiceException("只能管理自己创建的文章类型");
        }
        String newName = validateName(name);
        ArticleType sameName = articleTypeDao.findByUserIdAndName(owner.getId(), newName);
        if (sameName != null && !sameName.getId().equals(typeId)) {
            throw new ServiceException("该类型名称已存在，请更换");
        }
        existing.setName(newName);
        articleTypeDao.update(existing);
    }

    @Override
    public void delete(int typeId, User owner) {
        ArticleType existing = articleTypeDao.findById(typeId);
        if (existing == null) {
            throw new ServiceException("文章类型不存在");
        }
        if (!existing.getUserId().equals(owner.getId())) {
            throw new ServiceException("只能管理自己创建的文章类型");
        }
        int articleCount = articleDao.countByType(typeId);
        if (articleCount > 0) {
            throw new ServiceException("该类型下已有" + articleCount + "篇文章，不能删除");
        }
        articleTypeDao.delete(typeId);
    }

    /** 类型名称校验：1-20 个字符 */
    private String validateName(String name) {
        String value = WebUtil.trim(name);
        if (value.isEmpty()) {
            throw new ServiceException("请输入类型名称");
        }
        if (value.length() > 20) {
            throw new ServiceException("类型名称不能超过20个字符");
        }
        if (value.contains("<") || value.contains(">")) {
            throw new ServiceException("类型名称不能包含尖括号");
        }
        return value;
    }
}
