package com.readingnotes.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 点赞 / 收藏关系表操作，逻辑简单，使用注解方式即可。
 */
public interface InteractionMapper {

    @Select("SELECT COUNT(*) FROM note_like WHERE user_id = #{userId} AND note_id = #{noteId}")
    int existsLike(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Insert("INSERT INTO note_like (user_id, note_id) VALUES (#{userId}, #{noteId})")
    int insertLike(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Delete("DELETE FROM note_like WHERE user_id = #{userId} AND note_id = #{noteId}")
    int deleteLike(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Select("SELECT COUNT(*) FROM note_favorite WHERE user_id = #{userId} AND note_id = #{noteId}")
    int existsFavorite(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Insert("INSERT INTO note_favorite (user_id, note_id) VALUES (#{userId}, #{noteId})")
    int insertFavorite(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Delete("DELETE FROM note_favorite WHERE user_id = #{userId} AND note_id = #{noteId}")
    int deleteFavorite(@Param("userId") Long userId, @Param("noteId") Long noteId);
}
