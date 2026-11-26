package com.bs.service.impl;

import com.bs.dao.ArticleDao;
import com.bs.dao.ArticleTypeDao;
import com.bs.dao.impl.ArticleDaoImpl;
import com.bs.dao.impl.ArticleTypeDaoImpl;
import com.bs.entity.Article;
import com.bs.entity.ArticleType;
import com.bs.entity.User;
import com.bs.service.ArticleService;
import com.bs.service.ServiceException;
import com.bs.util.DateUtil;
import com.bs.util.PageBean;
import com.bs.util.WebUtil;

import java.util.List;

/**
 * 文章业务实现。
 */
public class ArticleServiceImpl implements ArticleService {

    private final ArticleDao articleDao = new ArticleDaoImpl();
    private final ArticleTypeDao articleTypeDao = new ArticleTypeDaoImpl();

    @Override
    public Article publish(Article article, User author) {
        if (author == null) {
            throw new ServiceException("请先登录");
        }
        validate(article, author);
        article.setUserId(author.getId());
        article.setPublishDate(DateUtil.now());
        article.setLastModifyDate(DateUtil.now());
        articleDao.insert(article);
        return article;
    }

    @Override
    public void update(Article article, User author) {
        Article existing = articleDao.findById(article.getId());
        if (existing == null) {
            throw new ServiceException("文章不存在或已被删除");
        }
        if (!existing.getUserId().equals(author.getId())) {
            throw new ServiceException("只能修改自己发表的文章");
        }
        validate(article, author);
        article.setUserId(author.getId());
        article.setLastModifyDate(DateUtil.now());
        int rows = articleDao.update(article);
        if (rows == 0) {
            throw new ServiceException("文章修改失败，请稍后重试");
        }
    }

    @Override
    public void delete(int articleId, User author) {
        Article existing = articleDao.findById(articleId);
        if (existing == null) {
            throw new ServiceException("文章不存在或已被删除");
        }
        if (!existing.getUserId().equals(author.getId())) {
            throw new ServiceException("只能删除自己发表的文章");
        }
        articleDao.delete(articleId);
    }

    @Override
    public Article findById(int articleId) {
        return articleDao.findById(articleId);
    }

    @Override
    public List<Article> latest(int limit) {
        return articleDao.findLatest(limit <= 0 ? 10 : limit);
    }

    @Override
    public PageBean<Article> findPage(Integer userId, Integer typeId, String keyword, String publishDate,
                                      int pageNo, int pageSize) {
        int size = pageSize <= 0 ? PageBean.DEFAULT_PAGE_SIZE : pageSize;
        String kw = WebUtil.trim(keyword);
        String date = WebUtil.trim(publishDate);
        int total = articleDao.count(userId, typeId, kw.isEmpty() ? null : kw, date.isEmpty() ? null : date);
        PageBean<Article> bean = new PageBean<Article>(Math.max(pageNo, 1), size, total, null);
        List<Article> list = articleDao.findPage(userId, typeId, kw.isEmpty() ? null : kw,
                date.isEmpty() ? null : date, bean.getStartIndex(), size);
        bean.setList(list);
        return bean;
    }

    @Override
    public int countAll() {
        return articleDao.countAll();
    }

    /** 校验文章字段，并确认类型属于当前用户 */
    private void validate(Article article, User author) {
        String title = WebUtil.trim(article.getTitle());
        if (title.isEmpty()) {
            throw new ServiceException("请输入文章标题");
        }
        if (title.length() > 100) {
            throw new ServiceException("文章标题不能超过100个字符");
        }
        article.setTitle(title);
        if (article.getTypeId() == null) {
            throw new ServiceException("请选择文章类型");
        }
        ArticleType type = articleTypeDao.findById(article.getTypeId());
        if (type == null || !type.getUserId().equals(author.getId())) {
            throw new ServiceException("文章类型不存在，请先创建自己的文章类型");
        }
        if (WebUtil.isBlankHtml(article.getContent())) {
            throw new ServiceException("请输入文章内容");
        }
        if (article.getContent().length() > 60000) {
            throw new ServiceException("文章内容过长，请精简后再提交");
        }
    }
}
