package com.campus.community.service;

import com.campus.community.common.PageResult;
import com.campus.community.dto.NoticeDTO;
import com.campus.community.vo.NoticeVO;

public interface NoticeService {
    PageResult<NoticeVO> list(String keyword, int page, int size);
    NoticeVO getById(Long id);
    void create(NoticeDTO dto);
    void update(Long id, NoticeDTO dto);
    void delete(Long id);
    void top(Long id, Integer isTop);
}
