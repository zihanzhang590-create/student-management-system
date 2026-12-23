package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.service.AuthService;
import com.zhangzihan.sms.service.StudentService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * 用户登录窗口：左侧品牌横幅，右侧登录表单，支持密码显隐、管理员/学生演示账号一键填充与注册。
 *
 * @author 张子涵
 */
public class LoginFrame extends JFrame {
    private final AuthService authService;
    private final StudentService studentService;
    private final Consumer<User> onLoginSuccess;

    private final JTextField usernameField = new JTextField("admin", 20);
    private final JPasswordField passwordField = new JPasswordField("123456", 20);

    public LoginFrame(AuthService authService, StudentService studentService, Consumer<User> onLoginSuccess) {
        super("学生管理系统 - 用户登录 | 张子涵");
        this.authService = authService;
        this.studentService = studentService;
        this.onLoginSuccess = onLoginSuccess;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 560);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildBanner(), BorderLayout.WEST);
        root.add(buildForm(), BorderLayout.CENTER);
        setContentPane(root);

        getRootPane().setDefaultButton(findLoginButton((JPanel) root.getComponent(1)));
    }

    private JPanel buildBanner() {
        JPanel banner = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(30, 64, 175), getWidth(), getHeight(), new Color(14, 165, 233));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // 装饰圆形
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(-80, -60, 260, 260);
                g2.fillOval(180, 360, 260, 260);
                g2.dispose();
            }
        };
        banner.setPreferredSize(new Dimension(380, 560));
        banner.setBorder(UiTheme.padding(48, 38, 32, 32));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel badge = new JLabel("JAVA 程序设计期末课程设计");
        badge.setFont(UiTheme.font(Font.BOLD, 14));
        badge.setForeground(new Color(224, 242, 254));
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("学生管理系统");
        title.setFont(UiTheme.font(Font.BOLD, 34));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel en = new JLabel("Student Management System");
        en.setFont(UiTheme.font(Font.PLAIN, 15));
        en.setForeground(new Color(186, 230, 253));
        en.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(badge);
        content.add(Box.createVerticalStrut(18));
        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(en);
        content.add(Box.createVerticalStrut(38));

        String[] features = {
                "学号自动生成唯一 · 增删改查",
                "姓名模糊检索 · 分课程成绩录入",
                "学习情况报表 · Excel 流式导出",
                "个人/多人柱状图 · 成绩分布图",
                "10 万级正态分布测试 · 双端权限"
        };
        for (String f : features) {
            JLabel item = new JLabel("✔  " + f);
            item.setFont(UiTheme.font(Font.PLAIN, 14));
            item.setForeground(new Color(240, 249, 255));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            content.add(item);
            content.add(Box.createVerticalStrut(12));
        }

        JPanel footer = new JPanel(new GridLayout(0, 1, 0, 6));
        footer.setOpaque(false);
        footer.setBorder(UiTheme.padding(0, 38, 26, 20));
        JLabel author = new JLabel("作者：张子涵");
        author.setFont(UiTheme.font(Font.BOLD, 16));
        author.setForeground(Color.WHITE);
        JLabel ref = new JLabel("参考课题：学生成绩管理系统");
        ref.setFont(UiTheme.font(Font.PLAIN, 12));
        ref.setForeground(new Color(224, 242, 254));
        footer.add(author);
        footer.add(ref);

        banner.add(content, BorderLayout.CENTER);
        banner.add(footer, BorderLayout.SOUTH);
        return banner;
    }

    private JPanel buildForm() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Color.WHITE);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(420, 470));

        JLabel hello = new JLabel("欢迎登录");
        hello.setFont(UiTheme.font(Font.BOLD, 28));
        hello.setForeground(UiTheme.TEXT_MAIN);
        hello.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("请使用管理员账号或学生学号登录系统");
        sub.setFont(UiTheme.font(Font.PLAIN, 14));
        sub.setForeground(UiTheme.TEXT_MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel uLabel = fieldLabel("登录账号（用户名 / 学号）");
        usernameField.setFont(UiTheme.font(Font.PLAIN, 15));
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(4, 10, 4, 10)));

        JLabel pLabel = fieldLabel("登录密码");
        passwordField.setFont(UiTheme.font(Font.PLAIN, 15));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(4, 10, 4, 10)));

        JCheckBox showPwd = new JCheckBox("显示密码");
        showPwd.setOpaque(false);
        showPwd.setFont(UiTheme.font(Font.PLAIN, 12));
        showPwd.setAlignmentX(Component.LEFT_ALIGNMENT);
        showPwd.addActionListener(e -> passwordField.setEchoChar(showPwd.isSelected() ? (char) 0 : '•'));

        JPanel demoBox = new JPanel();
        demoBox.setLayout(new BoxLayout(demoBox, BoxLayout.Y_AXIS));
        demoBox.setBackground(new Color(239, 246, 255));
        demoBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(191, 219, 254)), UiTheme.padding(10, 12, 10, 12)));
        demoBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 86));
        demoBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel d1 = new JLabel("管理员演示：admin / 123456（已自动填入）");
        d1.setFont(UiTheme.font(Font.BOLD, 12));
        d1.setForeground(UiTheme.PRIMARY_DARK);
        d1.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton fillStudentBtn = new JButton("一键填入学生端演示账号（学号 + 123456）");
        fillStudentBtn.setFont(UiTheme.font(Font.PLAIN, 12));
        fillStudentBtn.setBorderPainted(false);
        fillStudentBtn.setContentAreaFilled(false);
        fillStudentBtn.setForeground(UiTheme.PRIMARY);
        fillStudentBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        fillStudentBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        fillStudentBtn.addActionListener(e -> fillStudentDemoAccount());
        demoBox.add(d1);
        demoBox.add(Box.createVerticalStrut(6));
        demoBox.add(fillStudentBtn);

        JButton loginBtn = UiTheme.primaryButton("登  录");
        loginBtn.setName("loginButton");
        loginBtn.setFont(UiTheme.font(Font.BOLD, 16));
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.addActionListener(e -> doLogin());

        JButton registerBtn = UiTheme.lightButton("注册新用户（教师 / 管理员）");
        registerBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        registerBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerBtn.addActionListener(e -> openRegisterDialog());

        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> doLogin());

        form.add(hello);
        form.add(Box.createVerticalStrut(6));
        form.add(sub);
        form.add(Box.createVerticalStrut(24));
        form.add(uLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(14));
        form.add(pLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(passwordField);
        form.add(Box.createVerticalStrut(4));
        form.add(showPwd);
        form.add(Box.createVerticalStrut(12));
        form.add(demoBox);
        form.add(Box.createVerticalStrut(20));
        form.add(loginBtn);
        form.add(Box.createVerticalStrut(10));
        form.add(registerBtn);

        outer.add(form);
        return outer;
    }

    private static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiTheme.font(Font.BOLD, 13));
        l.setForeground(UiTheme.TEXT_MAIN);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private JButton findLoginButton(JPanel root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton && "loginButton".equals(c.getName())) return (JButton) c;
        }
        return null;
    }

    private void fillStudentDemoAccount() {
        List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
        if (all.isEmpty()) {
            JOptionPane.showMessageDialog(this, "当前还没有学生数据，请先以管理员身份登录并添加或生成学生。",
                    "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        usernameField.setText(all.get(0).getId());
        passwordField.setText(AuthService.DEFAULT_STUDENT_PASSWORD);
    }

    public void fillDemoAdmin() {
        usernameField.setText(AuthService.DEFAULT_ADMIN_USERNAME);
        passwordField.setText(AuthService.DEFAULT_ADMIN_PASSWORD);
    }

    private void doLogin() {
        try {
            User user = authService.login(usernameField.getText(), new String(passwordField.getPassword()));
            dispose();
            onLoginSuccess.accept(user);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "登录失败", JOptionPane.WARNING_MESSAGE);
            passwordField.selectAll();
            passwordField.requestFocusInWindow();
        }
    }

    private void openRegisterDialog() {
        RegisterDialog dialog = new RegisterDialog(this, authService, new UserRegistrationCallback() {
            @Override
            public void onRegistered(User user) {
                usernameField.setText(user.getUsername());
                passwordField.setText("");
                passwordField.requestFocusInWindow();
            }
        });
        dialog.setVisible(true);
    }

    @FunctionalInterface
    public interface UserRegistrationCallback {
        void onRegistered(User user);
    }
}
