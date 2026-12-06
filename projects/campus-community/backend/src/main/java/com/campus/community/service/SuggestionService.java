package com.campus.community.service;

import com.campus.community.common.PageResult;
import com.campus.community.dto.AuditDTO;
import com.campus.community.dto.SuggestionDTO;
import com.campus.community.vo.SuggestionVO;

public interface SuggestionService {
    PageResult<SuggestionVO> list(String status, String category, String keyword, int page, int size);
    SuggestionVO getById(Long id);
    void create(SuggestionDTO dto);
    void update(Long id, SuggestionDTO dto);
    void delete(Long id);
    void audit(Long id, AuditDTO dto);
    void updateStatus(Long id, String status, String remark);
    PageResult<SuggestionVO> mySuggestions(int page, int size);
}
