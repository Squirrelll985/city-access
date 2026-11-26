package hq.lastmakeup.design.springboot.service;

import com.github.pagehelper.PageInfo;
import hq.lastmakeup.design.springboot.entity.User;

/**
 * 用户业务接口。
 */
public interface UserService {

    User findByUsername(String username);

    User findById(Long userId);

    void register(String username, String password, String realName);

    PageInfo<User> page(int pageNum, int pageSize);

    void updateStatus(Long userId, Integer status);

    long count();
}
