package com.readingnotes.mapper;

import com.readingnotes.dto.NoteQuery;
import com.readingnotes.entity.Note;
import com.readingnotes.vo.CategoryStat;
import com.readingnotes.vo.OverviewRow;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface NoteMapper {

    List<Note> selectPage(NoteQuery query);

    long countPage(NoteQuery query);

    Note selectDetail(@Param("id") Long id, @Param("currentUserId") Long currentUserId);

    Note selectById(@Param("id") Long id);

    List<Note> selectFavorites(@Param("userId") Long userId,
                               @Param("currentUserId") Long currentUserId,
                               @Param("offset") int offset,
                               @Param("size") int size);

    long countFavorites(@Param("userId") Long userId);

    List<Note> selectHot(@Param("limit") int limit, @Param("currentUserId") Long currentUserId);

    List<CategoryStat> selectCategoryStats(@Param("userId") Long userId, @Param("onlyPublic") boolean onlyPublic);

    OverviewRow selectOverview(@Param("userId") Long userId);

    int insert(Note note);

    int update(Note note);

    int deleteById(@Param("id") Long id, @Param("userId") Long userId);

    int increaseView(@Param("id") Long id);

    int increaseLike(@Param("id") Long id);

    int decreaseLike(@Param("id") Long id);

    int increaseFavorite(@Param("id") Long id);

    int decreaseFavorite(@Param("id") Long id);

    int increaseComment(@Param("id") Long id);

    int decreaseComment(@Param("id") Long id);

    Note selectCounts(@Param("id") Long id);
}
