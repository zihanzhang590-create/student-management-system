package com.zhangzihan.sms.dao;

import com.zhangzihan.sms.model.User;

/**
 * 用户数据访问接口。
 *
 * @author 张子涵
 */
public interface UserDao {
    boolean insert(User user);

    User findByUsername(String username);

    boolean update(User user);

    long count();
}
