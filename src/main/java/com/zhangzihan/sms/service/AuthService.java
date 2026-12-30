package com.zhangzihan.sms.service;

import com.zhangzihan.sms.dao.StudentDao;
import com.zhangzihan.sms.dao.UserDao;
import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.util.PasswordUtil;

/**
 * 用户认证服务：支持管理员注册/登录、PBKDF2 密码校验、学生端按学号登录与修改密码。
 *
 * @author 张子涵
 */
public class AuthService {
    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "123456";
    public static final String DEFAULT_STUDENT_PASSWORD = "123456";

    private final UserDao userDao;
    private final StudentDao studentDao;

    public AuthService(UserDao userDao, StudentDao studentDao) {
        this.userDao = userDao;
        this.studentDao = studentDao;
    }

    /** 首次运行自动创建默认管理员账号 admin / 123456 */
    public void ensureDefaultAdmin() {
        if (userDao.findByUsername(DEFAULT_ADMIN_USERNAME) == null) {
            String salt = PasswordUtil.generateSaltHex();
            User admin = new User(DEFAULT_ADMIN_USERNAME, salt, PasswordUtil.hashPassword(DEFAULT_ADMIN_PASSWORD, salt),
                    User.ROLE_ADMIN, "", "张子涵（系统管理员）");
            userDao.insert(admin);
        }
    }

    /**
     * 登录验证：
     * 1. 优先在已注册用户库中匹配账号并校验 PBKDF2 哈希；
     * 2. 若账号是学生学号且尚未单独改密，可使用学生默认密码 123456 登录学生端。
     */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入登录账号");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("请输入登录密码");
        }
        String key = username.trim();
        User stored = userDao.findByUsername(key);
        if (stored != null) {
            if (!PasswordUtil.verify(password, stored.getSaltHex(), stored.getPasswordHashHex())) {
                throw new IllegalArgumentException("密码错误，请重新输入");
            }
            return stored;
        }

        Student stu = studentDao.findStudentById(key);
        if (stu != null) {
            if (!DEFAULT_STUDENT_PASSWORD.equals(password)) {
                throw new IllegalArgumentException("学生默认密码为 123456，或输入你已修改后的密码");
            }
            String salt = PasswordUtil.generateSaltHex();
            return new User(stu.getId(), salt, PasswordUtil.hashPassword(password, salt),
                    User.ROLE_STUDENT, stu.getId(), stu.getName());
        }
        throw new IllegalArgumentException("账号不存在：请核对管理员用户名或学生学号，也可点击“注册”创建账号");
    }

    /** 注册教师/管理员账号 */
    public User register(String username, String password, String confirmPassword, String displayName) {
        String name = username == null ? "" : username.trim();
        if (!name.matches("[A-Za-z0-9_]{3,20}")) {
            throw new IllegalArgumentException("用户名须为 3~20 位字母、数字或下划线");
        }
        // 学号为至少 10 位的纯数字（见 FileStudentDao.formatId），且登录时优先匹配用户库；
        // 若允许注册同形用户名，会导致对应（含将来分配的）学号的学生无法登录
        if (name.matches("[0-9]{10,}")) {
            throw new IllegalArgumentException("用户名不能为 10 位及以上纯数字，以免与学生学号冲突");
        }
        validatePassword(password);
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }
        if (userDao.findByUsername(name) != null) {
            throw new IllegalArgumentException("用户名已存在：" + name);
        }
        String salt = PasswordUtil.generateSaltHex();
        String dn = (displayName == null || displayName.trim().isEmpty()) ? name : displayName.trim();
        User user = new User(name, salt, PasswordUtil.hashPassword(password, salt),
                User.ROLE_ADMIN, "", dn);
        userDao.insert(user);
        return user;
    }

    /** 修改当前用户密码（学生用户首次改密后写入用户库覆盖默认密码） */
    public void changePassword(User current, String oldPassword, String newPassword, String confirmPassword) {
        validatePassword(newPassword);
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的新密码不一致");
        }
        User stored = userDao.findByUsername(current.getUsername());
        if (stored != null) {
            if (oldPassword == null || !PasswordUtil.verify(oldPassword, stored.getSaltHex(), stored.getPasswordHashHex())) {
                throw new IllegalArgumentException("原密码不正确");
            }
        } else {
            if (!DEFAULT_STUDENT_PASSWORD.equals(oldPassword)) {
                throw new IllegalArgumentException("原密码不正确（未修改过的学生默认密码为 123456）");
            }
        }
        String salt = PasswordUtil.generateSaltHex();
        User updated = new User(current.getUsername(), salt, PasswordUtil.hashPassword(newPassword, salt),
                current.getRole(), current.getStudentId(), current.getDisplayName());
        if (stored != null) {
            userDao.update(updated);
        } else {
            userDao.insert(updated);
        }
    }

    private static void validatePassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 32) {
            throw new IllegalArgumentException("密码长度须为 6~32 位");
        }
    }
}
