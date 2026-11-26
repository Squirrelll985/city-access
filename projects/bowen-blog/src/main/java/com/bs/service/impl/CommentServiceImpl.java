package com.bs.service.impl;

import com.bs.dao.ArticleDao;
import com.bs.dao.CommentDao;
import com.bs.dao.impl.ArticleDaoImpl;
import com.bs.dao.impl.CommentDaoImpl;
import com.bs.entity.Article;
import com.bs.entity.Comment;
import com.bs.entity.User;
import com.bs.service.CommentService;
import com.bs.service.ServiceException;
import com.bs.util.DateUtil;
import com.bs.util.PageBean;
import com.bs.util.WebUtil;

import java.util.List;

/**
 * 评论业务实现：支持对文章评论，也支持对已有评论回复。
 */
public class CommentServiceImpl implements CommentService {

    private final CommentDao commentDao = new CommentDaoImpl();
    private final ArticleDao articleDao = new ArticleDaoImpl();

    @Override
    public void add(Comment comment, User user) {
        if (user == null) {
            throw new ServiceException("请先登录后再发表评论");
        }
        if (comment == null || comment.getArticleId() == null) {
            throw new ServiceException("评论的文章不存在");
        }
        Article article = articleDao.findById(comment.getArticleId());
        if (article == null) {
            throw new ServiceException("文章不存在或已被删除");
        }
        String content = WebUtil.trim(comment.getContent());
        if (content.isEmpty()) {
            throw new ServiceException("请输入评论内容");
        }
        if (content.length() > 500) {
            throw new ServiceException("评论内容不能超过500个字符");
        }
        int parentId = comment.getParentId() == null ? 0 : comment.getParentId();
        if (parentId > 0) {
            Comment parent = commentDao.findById(parentId);
            if (parent == null || !parent.getArticleId().equals(comment.getArticleId())) {
                throw new ServiceException("要回复的评论不存在");
            }
        }
        comment.setContent(content);
        comment.setParentId(parentId);
        comment.setUserId(user.getId());
        comment.setStatus(1);
        comment.setCreateDate(DateUtil.now());
        commentDao.insert(comment);
    }

    @Override
    public List<Comment> listByArticle(int articleId, boolean includeDisabled) {
        return commentDao.findByArticle(articleId, includeDisabled);
    }

    @Override
    public PageBean<Comment> adminPage(Integer status, int pageNo, int pageSize) {
        int size = pageSize <= 0 ? PageBean.DEFAULT_PAGE_SIZE : pageSize;
        int total = commentDao.count(status);
        PageBean<Comment> bean = new PageBean<Comment>(Math.max(pageNo, 1), size, total, null);
        bean.setList(commentDao.findPage(status, bean.getStartIndex(), size));
        return bean;
    }

    @Override
    public void changeStatus(int commentId, int status) {
        if (status != 0 && status != 1) {
            throw new ServiceException("评论状态不合法");
        }
        if (commentDao.findById(commentId) == null) {
            throw new ServiceException("评论不存在");
        }
        commentDao.updateStatus(commentId, status);
    }

    @Override
    public int countByArticle(int articleId) {
        return commentDao.countByArticle(articleId);
    }
}
