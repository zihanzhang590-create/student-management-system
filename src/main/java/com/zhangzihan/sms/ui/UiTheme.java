package com.zhangzihan.sms.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.util.Enumeration;

/**
 * 统一界面主题与字体，避免中文界面出现宋体小字或乱码。
 *
 * @author 张子涵
 */
public final class UiTheme {
    public static final String FONT_FAMILY = "Microsoft YaHei UI";
    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color PRIMARY_DARK = new Color(30, 64, 175);
    public static final Color NAVY = new Color(15, 23, 42);
    public static final Color BG = new Color(241, 245, 249);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT_MAIN = new Color(30, 41, 59);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);
    public static final Color BORDER = new Color(226, 232, 240);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color WARNING = new Color(217, 119, 6);

    private UiTheme() {
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    public static void apply() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        FontUIResource base = new FontUIResource(font(Font.PLAIN, 14));
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource || value instanceof javax.swing.plaf.FontUIResource) {
                UIManager.put(key, base);
            } else if (value instanceof Font) {
                Font old = (Font) value;
                UIManager.put(key, new FontUIResource(font(old.getStyle(), Math.max(12, old.getSize()))));
            }
        }
        UIManager.put("Table.rowHeight", 28);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.selectionBackground", new Color(219, 234, 254));
        UIManager.put("Table.selectionForeground", TEXT_MAIN);
        UIManager.put("OptionPane.messageFont", font(Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", font(Font.PLAIN, 13));
        // 兜底：弹窗等原生默认 JButton 使用深字浅底，避免浅色文字
        UIManager.put("Button.foreground", TEXT_MAIN);
        UIManager.put("Button.background", new Color(243, 244, 246));
        UIManager.put("Button.select", new Color(219, 234, 254));
    }

    public static JButton primaryButton(String text) {
        return coloredButton(text, PRIMARY, Color.WHITE);
    }

    public static JButton successButton(String text) {
        // 按钮专用深绿底（#15803D），白字 WCAG 对比度 5.02，比图表浅绿更清晰
        return coloredButton(text, new Color(21, 128, 61), Color.WHITE);
    }

    public static JButton dangerButton(String text) {
        return coloredButton(text, DANGER, Color.WHITE);
    }

    public static JButton warningButton(String text) {
        // 按钮专用深琥珀底（#B45309），白字 WCAG 对比度 5.02
        return coloredButton(text, new Color(180, 83, 9), Color.WHITE);
    }

    public static JButton coloredButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        FlatButtonUI.applyTo(b, bg, fg);
        b.setFont(font(Font.BOLD, 13));
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton lightButton(String text) {
        JButton b = new JButton(text);
        FlatButtonUI.applyTo(b, Color.WHITE, TEXT_MAIN);
        b.setFont(font(Font.PLAIN, 13));
        b.setBorder(new EmptyBorder(7, 14, 7, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static EmptyBorder padding(int top, int left, int bottom, int right) {
        return new EmptyBorder(top, left, bottom, right);
    }

    public static void warn(java.awt.Component parent, String msg) {
        javax.swing.JOptionPane.showMessageDialog(parent, msg, "提示", javax.swing.JOptionPane.WARNING_MESSAGE);
    }

    public static void info(java.awt.Component parent, String msg) {
        javax.swing.JOptionPane.showMessageDialog(parent, msg, "操作成功", javax.swing.JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(java.awt.Component parent, String msg) {
        javax.swing.JOptionPane.showMessageDialog(parent, msg, "操作失败", javax.swing.JOptionPane.ERROR_MESSAGE);
    }
}
