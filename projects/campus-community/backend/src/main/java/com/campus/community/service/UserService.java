package com.campus.community.service;

import com.campus.community.common.PageResult;
import com.campus.community.dto.UserDTO;
import com.campus.community.vo.UserVO;

import java.util.List;

public interface UserService {
    PageResult<UserVO> list(String keyword, String roleType, Integer status, int page, int size);
    UserVO getById(Long id);
    void create(UserDTO dto);
    void update(Long id, UserDTO dto);
    void delete(Long id);
    void batchDelete(List<Long> ids);
    void updateStatus(Long id, Integer status);
    void assignRoles(Long id, List<Long> roleIds);
}
