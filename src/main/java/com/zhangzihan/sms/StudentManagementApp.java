package com.zhangzihan.sms;

import com.zhangzihan.sms.dao.FileStudentDao;
import com.zhangzihan.sms.dao.FileUserDao;
import com.zhangzihan.sms.service.AuthService;
import com.zhangzihan.sms.service.DemoDataGenerator;
import com.zhangzihan.sms.service.StudentService;
import com.zhangzihan.sms.ui.LoginFrame;
import com.zhangzihan.sms.ui.MainFrame;
import com.zhangzihan.sms.ui.UiTheme;

import javax.swing.*;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;

/**
 * 学生管理系统主入口。
 *
 * <p>作者：张子涵<br>
 * 课程：JAVA 程序设计期末课程设计<br>
 * 参考课题：https://www.cnblogs.com/kawajiang/p/7062407.html</p>
 *
 * <p>运行方式：java -cp out com.zhangzihan.sms.StudentManagementApp</p>
 */
public final class StudentManagementApp {
    private static AuthService authService;
    private static StudentService studentService;
    private static FileStudentDao studentDao;

    private StudentManagementApp() {
    }

    public static void main(String[] args) {
        try {
            System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8.name()));
            System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8.name()));
        } catch (UnsupportedEncodingException ignored) {
        }

        String dataDir = System.getProperty("app.data.dir", "data");
        String autoLogin = null;
        boolean resetDemo = false;
        boolean resetAndExit = false;
        for (int i = 0; i < args.length; i++) {
            if ("--data-dir".equals(args[i]) && i + 1 < args.length) {
                dataDir = args[++i];
            } else if ("--auto-login".equals(args[i]) && i + 1 < args.length) {
                autoLogin = args[++i];
            } else if ("--reset-demo".equals(args[i])) {
                resetDemo = true;
            } else if ("--reset-and-exit".equals(args[i])) {
                resetDemo = true;
                resetAndExit = true;
            }
        }

        final String resolvedDataDir = dataDir;
        final String autoLoginAccount = autoLogin;
        final boolean doResetDemo = resetDemo;
        final boolean exitAfterReset = resetAndExit;

        System.out.println("==================================================================");
        System.out.println("          学生管理系统 Student Management System (Java Swing)");
        System.out.println("          作者：张子涵   |   JAVA 程序设计期末课程设计");
        System.out.println("==================================================================");
        System.out.println("数据存储目录：" + Paths.get(dataDir).toAbsolutePath().normalize());

        UiTheme.apply();

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    studentDao = new FileStudentDao(Paths.get(resolvedDataDir));
                    FileUserDao userDao = new FileUserDao(Paths.get(resolvedDataDir));
                    authService = new AuthService(userDao, studentDao);
                    authService.ensureDefaultAdmin();
                    if (doResetDemo) {
                        int resetCount = DemoDataGenerator.resetToDemoData(studentDao);
                        System.out.println("已恢复初始演示数据：" + resetCount + " 名学生（自动备份原数据文件）。");
                        if (exitAfterReset) {
                            System.out.println("演示数据恢复完成，程序正常退出。");
                            return;
                        }
                    } else {
                        int seeded = DemoDataGenerator.seedIfEmpty(studentDao);
                        if (seeded > 0) {
                            System.out.println("首次运行已初始化 " + seeded + " 名演示学生数据（含同名“李浩然”用于模糊查询演示）。");
                        }
                    }
                    studentService = new StudentService(studentDao);
                    System.out.println("当前学生人数：" + studentDao.count());
                    System.out.println("管理员演示账号：admin / 123456；学生演示账号：任意学号 / 123456");

                    if (autoLoginAccount != null && !autoLoginAccount.trim().isEmpty()) {
                        loginAndOpen(autoLoginAccount.trim().equals("admin")
                                ? authService.login("admin", AuthService.DEFAULT_ADMIN_PASSWORD)
                                : loginStudentAuto(autoLoginAccount.trim()));
                        return;
                    }
                    showLogin();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(null, "系统启动失败：" + ex.getMessage(), "启动错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private static com.zhangzihan.sms.model.User loginStudentAuto(String id) {
        if ("first".equalsIgnoreCase(id)) {
            java.util.List<com.zhangzihan.sms.model.Student> all =
                    studentService.search("", StudentService.SEARCH_ALL);
            if (all.isEmpty()) throw new IllegalStateException("当前没有任何学生数据，请先以管理员身份添加学生。");
            com.zhangzihan.sms.model.Student first = all.get(0);
            System.out.println("学生端直达演示自动选用学号：" + first.getId() + "（" + first.getName() + "）");
            id = first.getId();
        }
        com.zhangzihan.sms.model.Student s = studentService.findById(id);
        if (s == null) throw new IllegalArgumentException("未找到学号 " + id);
        return new com.zhangzihan.sms.model.User(s.getId(), "", "", com.zhangzihan.sms.model.User.ROLE_STUDENT,
                s.getId(), s.getName());
    }

    private static void showLogin() {
        LoginFrame login = new LoginFrame(authService, studentService, user -> loginAndOpen(user));
        login.setVisible(true);
    }

    private static void loginAndOpen(com.zhangzihan.sms.model.User user) {
        MainFrame frame = new MainFrame(user, authService, studentService, studentDao, new Runnable() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        showLogin();
                    }
                });
            }
        });
        frame.setVisible(true);
    }
}
