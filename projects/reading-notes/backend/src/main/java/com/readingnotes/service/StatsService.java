package com.readingnotes.service;

import com.readingnotes.mapper.NoteMapper;
import com.readingnotes.vo.CategoryStat;
import com.readingnotes.vo.OverviewRow;
import com.readingnotes.vo.OverviewVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StatsService {

    private final NoteMapper noteMapper;

    public StatsService(NoteMapper noteMapper) {
        this.noteMapper = noteMapper;
    }

    public OverviewVO overview(Long userId) {
        OverviewRow row = noteMapper.selectOverview(userId);
        List<CategoryStat> categories = noteMapper.selectCategoryStats(userId, false);
        return new OverviewVO(
                row.getNoteCount(),
                row.getLikeCount(),
                row.getFavoriteCount(),
                row.getViewCount(),
                row.getCommentCount(),
                row.getWeekNotes(),
                categories
        );
    }
}
