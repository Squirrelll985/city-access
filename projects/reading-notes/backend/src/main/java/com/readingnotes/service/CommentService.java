package com.readingnotes.service;

import com.readingnotes.common.BusinessException;
import com.readingnotes.common.PageResult;
import com.readingnotes.dto.CommentRequest;
import com.readingnotes.entity.Comment;
import com.readingnotes.entity.Note;
import com.readingnotes.mapper.CommentMapper;
import com.readingnotes.mapper.NoteMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final NoteMapper noteMapper;
    private final NoteService noteService;

    public CommentService(CommentMapper commentMapper, NoteMapper noteMapper, NoteService noteService) {
        this.commentMapper = commentMapper;
        this.noteMapper = noteMapper;
        this.noteService = noteService;
    }

    public PageResult<Comment> list(Long noteId, Long currentUserId, int page, int size) {
        noteService.requireVisible(noteId, currentUserId);
        page = Math.max(page, 1);
        size = Math.min(Math.max(size, 1), 50);
        long total = commentMapper.countByNote(noteId);
        List<Comment> comments = total == 0
                ? List.of()
                : commentMapper.selectByNote(noteId, (page - 1) * size, size);
        return PageResult.of(comments, total, page, size);
    }

    @Transactional
    public Comment add(Long noteId, Long userId, CommentRequest request) {
        noteService.requireVisible(noteId, userId);
        Comment comment = new Comment();
        comment.setNoteId(noteId);
        comment.setUserId(userId);
        comment.setContent(request.content().trim());
        commentMapper.insert(comment);
        noteMapper.increaseComment(noteId);
        return commentMapper.selectById(comment.getId());
    }

    @Transactional
    public void delete(Long commentId, Long userId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw BusinessException.notFound("评论不存在或已被删除");
        }
        Note note = noteMapper.selectById(comment.getNoteId());
        if (note == null) {
            throw BusinessException.notFound("笔记不存在或已被删除");
        }
        boolean commentOwner = Objects.equals(comment.getUserId(), userId);
        boolean noteOwner = Objects.equals(note.getUserId(), userId);
        if (!commentOwner && !noteOwner) {
            throw BusinessException.forbidden("没有权限删除这条评论");
        }
        commentMapper.deleteById(commentId);
        noteMapper.decreaseComment(note.getId());
    }
}
