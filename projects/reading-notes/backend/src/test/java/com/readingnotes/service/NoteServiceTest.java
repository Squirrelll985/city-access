package com.readingnotes.service;

import com.readingnotes.common.BusinessException;
import com.readingnotes.dto.LikeResult;
import com.readingnotes.dto.NoteRequest;
import com.readingnotes.entity.Note;
import com.readingnotes.mapper.InteractionMapper;
import com.readingnotes.mapper.NoteMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    private NoteMapper noteMapper;

    @Mock
    private InteractionMapper interactionMapper;

    @InjectMocks
    private NoteService noteService;

    private NoteRequest request() {
        return new NoteRequest("标题", "书名", "作者", "文学", "", "", "正文内容", 5, true, "标签");
    }

    @Test
    void updateRejectsOtherUsersNote() {
        Note note = new Note();
        note.setId(1L);
        note.setUserId(2L);
        when(noteMapper.selectById(1L)).thenReturn(note);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> noteService.update(1L, 99L, request()));

        assertEquals(403, exception.getCode());
        verify(noteMapper, never()).update(any(Note.class));
    }

    @Test
    void detailHidesPrivateNoteFromOthers() {
        Note note = new Note();
        note.setId(12L);
        note.setUserId(1L);
        note.setIsPublic(false);
        when(noteMapper.selectDetail(12L, 99L)).thenReturn(note);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> noteService.detail(12L, 99L));

        assertEquals(404, exception.getCode());
        verify(noteMapper, never()).increaseView(anyLong());
    }

    @Test
    void detailIncreasesViewCount() {
        Note note = new Note();
        note.setId(1L);
        note.setUserId(1L);
        note.setIsPublic(true);
        note.setViewCount(10);
        when(noteMapper.selectDetail(1L, 1L)).thenReturn(note);

        Note result = noteService.detail(1L, 1L);

        assertEquals(11, result.getViewCount());
        verify(noteMapper).increaseView(1L);
    }

    @Test
    void toggleLikeCreatesAndRemovesRelation() {
        Note note = new Note();
        note.setId(1L);
        note.setUserId(1L);
        note.setIsPublic(true);
        when(noteMapper.selectById(1L)).thenReturn(note);
        when(noteMapper.selectCounts(1L)).thenReturn(new Note());

        when(interactionMapper.existsLike(7L, 1L)).thenReturn(0);
        LikeResult first = noteService.toggleLike(1L, 7L);
        assertTrue(first.liked());
        verify(interactionMapper).insertLike(7L, 1L);
        verify(noteMapper).increaseLike(1L);

        when(interactionMapper.existsLike(7L, 1L)).thenReturn(1);
        LikeResult second = noteService.toggleLike(1L, 7L);
        assertFalse(second.liked());
        verify(interactionMapper).deleteLike(7L, 1L);
        verify(noteMapper).decreaseLike(1L);
    }
}
