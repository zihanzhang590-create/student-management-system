package com.zhangzihan.sms.model;

/**
 * 登录用户实体。管理员账号密码经 PBKDF2 加盐哈希存储；学生用户也可绑定个人密码。
 *
 * @author 张子涵
 */
public class User {
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_STUDENT = "STUDENT";

    private final String username;
    private final String saltHex;
    private final String passwordHashHex;
    private final String role;
    private final String studentId; // 学生角色对应学号，管理员为 ""
    private final String displayName;

    public User(String username, String saltHex, String passwordHashHex,
                String role, String studentId, String displayName) {
        this.username = username;
        this.saltHex = saltHex;
        this.passwordHashHex = passwordHashHex;
        this.role = role;
        this.studentId = studentId == null ? "" : studentId;
        this.displayName = displayName;
    }

    public String getUsername() {
        return username;
    }

    public String getSaltHex() {
        return saltHex;
    }

    public String getPasswordHashHex() {
        return passwordHashHex;
    }

    public String getRole() {
        return role;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }

    public User withPassword(String newSaltHex, String newHashHex) {
        return new User(username, newSaltHex, newHashHex, role, studentId, displayName);
    }

    public String toDataRow() {
        return String.join("\t",
                Student.escape(username),
                Student.escape(saltHex),
                Student.escape(passwordHashHex),
                Student.escape(role),
                Student.escape(studentId),
                Student.escape(displayName));
    }

    public static User fromDataRow(String line) {
        String[] parts = Student.splitEscaped(line, 6);
        if (parts.length != 6) {
            throw new IllegalArgumentException("用户数据格式错误");
        }
        return new User(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5]);
    }
}
