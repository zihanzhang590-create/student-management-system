package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.service.AuthService;

import javax.swing.*;
import java.awt.*;

/**
 * 用户注册对话框。
 *
 * @author 张子涵
 */
public class RegisterDialog extends JDialog {
    private final JTextField usernameField = new JTextField(18);
    private final JTextField displayField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private boolean succeeded = false;

    public RegisterDialog(Window owner, final AuthService authService,
                          final LoginFrame.UserRegistrationCallback callback) {
        super(owner, "注册新用户", ModalityType.APPLICATION_MODAL);
        setSize(420, 340);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(UiTheme.padding(20, 24, 20, 24));
        root.setBackground(Color.WHITE);

        JLabel title = new JLabel("创建教师 / 管理员账号");
        title.setFont(UiTheme.font(Font.BOLD, 20));
        title.setForeground(UiTheme.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(4, 2, 12, 12));
        grid.setOpaque(false);
        grid.add(new JLabel("用户名（3~20位字母数字）"));
        grid.add(usernameField);
        grid.add(new JLabel("姓名 / 昵称"));
        grid.add(displayField);
        grid.add(new JLabel("登录密码（6~32位）"));
        grid.add(passwordField);
        grid.add(new JLabel("确认密码"));
        grid.add(confirmField);
        root.add(grid, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton cancel = UiTheme.lightButton("取消");
        JButton ok = UiTheme.primaryButton("立即注册");
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            try {
                User u = authService.register(usernameField.getText(),
                        new String(passwordField.getPassword()),
                        new String(confirmField.getPassword()), displayField.getText());
                succeeded = true;
                JOptionPane.showMessageDialog(this, "注册成功！账号：" + u.getUsername() + "，请登录。",
                        "注册成功", JOptionPane.INFORMATION_MESSAGE);
                if (callback != null) callback.onRegistered(u);
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "注册失败", JOptionPane.WARNING_MESSAGE);
            }
        });
        buttons.add(cancel);
        buttons.add(ok);
        root.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(ok);
        setContentPane(root);
    }

    public boolean isSucceeded() {
        return succeeded;
    }
}
