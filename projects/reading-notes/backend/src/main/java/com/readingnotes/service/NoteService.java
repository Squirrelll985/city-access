package com.readingnotes.service;

import com.readingnotes.common.BusinessException;
import com.readingnotes.common.PageResult;
import com.readingnotes.dto.FavoriteResult;
import com.readingnotes.dto.LikeResult;
import com.readingnotes.dto.NoteQuery;
import com.readingnotes.dto.NoteRequest;
import com.readingnotes.entity.Note;
import com.readingnotes.mapper.InteractionMapper;
import com.readingnotes.mapper.NoteMapper;
import com.readingnotes.vo.CategoryStat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class NoteService {

    private static final Set<String> SORTS = Set.of("latest", "hot", "views", "oldest");
    private static final int MAX_PAGE_SIZE = 50;

    private final NoteMapper noteMapper;
    private final InteractionMapper interactionMapper;

    public NoteService(NoteMapper noteMapper, InteractionMapper interactionMapper) {
        this.noteMapper = noteMapper;
        this.interactionMapper = interactionMapper;
    }

    public PageResult<Note> list(NoteQuery query) {
        normalize(query);
        long total = noteMapper.countPage(query);
        List<Note> notes = total == 0 ? List.of() : noteMapper.selectPage(query);
        return PageResult.of(notes, total, query.getPage(), query.getSize());
    }

    /**
     * 查看详情：校验可见性、累加浏览量。
     */
    public Note detail(Long id, Long currentUserId) {
        Note note = noteMapper.selectDetail(id, currentUserId);
        if (note == null || !visible(note, currentUserId)) {
            throw BusinessException.notFound("笔记不存在或已被删除");
        }
        noteMapper.increaseView(id);
        note.setViewCount((note.getViewCount() == null ? 0 : note.getViewCount()) + 1);
        return note;
    }

    @Transactional
    public Note create(Long userId, NoteRequest request) {
        Note note = new Note();
        note.setUserId(userId);
        applyRequest(note, request);
        noteMapper.insert(note);
        return noteMapper.selectDetail(note.getId(), userId);
    }

    @Transactional
    public Note update(Long noteId, Long userId, NoteRequest request) {
        Note note = noteMapper.selectById(noteId);
        if (note == null) {
            throw BusinessException.notFound("笔记不存在或已被删除");
        }
        if (!Objects.equals(note.getUserId(), userId)) {
            throw BusinessException.forbidden("只能编辑自己的笔记");
        }
        note.setUserId(userId);
        applyRequest(note, request);
        noteMapper.update(note);
        return noteMapper.selectDetail(noteId, userId);
    }

    @Transactional
    public void delete(Long noteId, Long userId) {
        Note note = noteMapper.selectById(noteId);
        if (note == null) {
            throw BusinessException.notFound("笔记不存在或已被删除");
        }
        if (!Objects.equals(note.getUserId(), userId)) {
            throw BusinessException.forbidden("只能删除自己的笔记");
        }
        noteMapper.deleteById(noteId, userId);
    }

    public PageResult<Note> favorites(Long userId, int page, int size) {
        page = Math.max(page, 1);
        size = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        long total = noteMapper.countFavorites(userId);
        List<Note> notes = total == 0
                ? List.of()
                : noteMapper.selectFavorites(userId, userId, (page - 1) * size, size);
        return PageResult.of(notes, total, page, size);
    }

    public List<Note> hot(Long currentUserId, int limit) {
        limit = Math.min(Math.max(limit, 1), 10);
        return noteMapper.selectHot(limit, currentUserId);
    }

    public List<CategoryStat> categories() {
        return noteMapper.selectCategoryStats(null, true);
    }

    @Transactional
    public LikeResult toggleLike(Long noteId, Long userId) {
        requireVisible(noteId, userId);
        boolean liked;
        if (interactionMapper.existsLike(userId, noteId) > 0) {
            interactionMapper.deleteLike(userId, noteId);
            noteMapper.decreaseLike(noteId);
            liked = false;
        } else {
            interactionMapper.insertLike(userId, noteId);
            noteMapper.increaseLike(noteId);
            liked = true;
        }
        Note counts = noteMapper.selectCounts(noteId);
        int likeCount = counts == null || counts.getLikeCount() == null ? 0 : counts.getLikeCount();
        return new LikeResult(liked, likeCount);
    }

    @Transactional
    public FavoriteResult toggleFavorite(Long noteId, Long userId) {
        requireVisible(noteId, userId);
        boolean favorited;
        if (interactionMapper.existsFavorite(userId, noteId) > 0) {
            interactionMapper.deleteFavorite(userId, noteId);
            noteMapper.decreaseFavorite(noteId);
            favorited = false;
        } else {
            interactionMapper.insertFavorite(userId, noteId);
            noteMapper.increaseFavorite(noteId);
            favorited = true;
        }
        Note counts = noteMapper.selectCounts(noteId);
        int favoriteCount = counts == null || counts.getFavoriteCount() == null ? 0 : counts.getFavoriteCount();
        return new FavoriteResult(favorited, favoriteCount);
    }

    /**
     * 供评论等模块复用：校验笔记存在且当前用户可见。
     */
    public Note requireVisible(Long noteId, Long currentUserId) {
        Note note = noteMapper.selectById(noteId);
        if (note == null || !visible(note, currentUserId)) {
            throw BusinessException.notFound("笔记不存在或已被删除");
        }
        return note;
    }

    private boolean visible(Note note, Long currentUserId) {
        return Boolean.TRUE.equals(note.getIsPublic()) || Objects.equals(note.getUserId(), currentUserId);
    }

    private void normalize(NoteQuery query) {
        int page = Math.max(query.getPage(), 1);
        int size = Math.min(Math.max(query.getSize(), 1), MAX_PAGE_SIZE);
        query.setPage(page);
        query.setSize(size);
        query.setOffset((page - 1) * size);
        query.setSort(SORTS.contains(query.getSort()) ? query.getSort() : "latest");
        if (query.getKeyword() != null) {
            String keyword = query.getKeyword().trim();
            query.setKeyword(keyword.length() > 50 ? keyword.substring(0, 50) : keyword);
        }
        if (query.getCategory() != null) {
            String category = query.getCategory().trim();
            query.setCategory(category.isEmpty() || "全部".equals(category) ? null : category);
        }
        if (query.getIncludePrivate() == null) {
            query.setIncludePrivate(false);
        }
    }

    private void applyRequest(Note note, NoteRequest request) {
        note.setTitle(request.title().trim());
        note.setBookName(request.bookName().trim());
        note.setBookAuthor(request.bookAuthor() == null ? "" : request.bookAuthor().trim());
        String category = request.category() == null ? "" : request.category().trim();
        note.setCategory(category.isEmpty() ? "其他" : category);
        note.setCover(request.cover() == null ? "" : request.cover().trim());
        note.setContent(request.content().trim());
        String summary = request.summary() == null ? "" : request.summary().trim();
        note.setSummary(summary.isEmpty() ? buildSummary(note.getContent()) : summary);
        note.setRating(request.rating() == null ? 5 : Math.min(Math.max(request.rating(), 0), 5));
        note.setIsPublic(request.isPublic() == null || request.isPublic());
        note.setTags(request.tags() == null ? "" : request.tags().trim());
    }

    private String buildSummary(String content) {
        String plain = content.replaceAll("\\s+", " ").trim();
        return plain.length() <= 80 ? plain : plain.substring(0, 80) + "…";
    }
}
