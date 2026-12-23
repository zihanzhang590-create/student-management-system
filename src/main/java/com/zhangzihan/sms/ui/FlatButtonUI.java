package com.zhangzihan.sms.ui;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * 自绘扁平按钮外观（FlatButtonUI）。
 *
 * <p>背景：Windows 系统外观（WindowsLookAndFeel）下的 JButton 默认使用原生主题绘制浅灰底色，
 * 会忽略代码中 setBackground 指定的蓝/绿/红/深色背景，却仍按 setForeground 画出白色文字，
 * 造成“浅色字叠在浅灰按钮上看不清”。本类直接接管 JButton 绘制，严格使用按钮自身的背景色与前景色，
 * 并加入悬停、按下、禁用三态反馈与 WCAG 对比度兜底，保证任何按钮文字都清晰可读。</p>
 *
 * @author 张子涵
 */
public class FlatButtonUI extends BasicButtonUI {

    private static final int ARC = 10;
    private static final Color LIGHT_HOVER_BG = new Color(239, 246, 255);
    private static final Color LIGHT_PRESSED_BG = new Color(219, 234, 254);
    private static final Color LIGHT_BORDER = new Color(203, 213, 225);
    private static final Color LIGHT_HOVER_BORDER = new Color(96, 165, 250);
    private static final Color DISABLED_BG = new Color(226, 232, 240);
    private static final Color DISABLED_FG = new Color(71, 85, 105);
    private static final Color DARK_TEXT = new Color(30, 41, 59);

    @Override
    public void paint(Graphics g, JComponent c) {
        AbstractButton button = (AbstractButton) c;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            paintBackground(g2, button);
            paintContent(g2, button);
        } finally {
            g2.dispose();
        }
    }

    private void paintBackground(Graphics2D g2, AbstractButton button) {
        int w = button.getWidth();
        int h = button.getHeight();
        if (w <= 0 || h <= 0 || !button.isContentAreaFilled()) {
            return;
        }
        Color base = button.getBackground() != null ? button.getBackground() : Color.WHITE;
        boolean light = relativeLuminance(base) > 0.82;
        boolean enabled = button.isEnabled();
        boolean pressed = enabled && button.getModel().isPressed() && button.getModel().isArmed();
        boolean rollover = enabled && button.getModel().isRollover();

        Color fill;
        Color border;
        if (!enabled) {
            fill = DISABLED_BG;
            border = LIGHT_BORDER;
        } else if (light) {
            if (pressed) {
                fill = LIGHT_PRESSED_BG;
                border = LIGHT_HOVER_BORDER;
            } else if (rollover) {
                fill = LIGHT_HOVER_BG;
                border = LIGHT_HOVER_BORDER;
            } else {
                fill = base;
                border = LIGHT_BORDER;
            }
        } else {
            if (pressed) {
                fill = scale(base, 0.80f);
            } else if (rollover) {
                fill = blend(base, Color.WHITE, 0.04f);
            } else {
                fill = base;
            }
            border = scale(fill, 0.88f);
        }

        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w, h, ARC, ARC);
        g2.setColor(border);
        g2.drawRoundRect(0, 0, w - 1, h - 1, ARC, ARC);
    }

    private void paintContent(Graphics2D g2, AbstractButton button) {
        String text = button.getText();
        Font font = button.getFont();
        Icon icon = button.getIcon();
        if ((text == null || text.isEmpty()) && icon == null) {
            return;
        }
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics(font);

        Color base = button.getBackground() != null ? button.getBackground() : Color.WHITE;
        Color fg = button.getForeground() != null ? button.getForeground() : DARK_TEXT;
        if (!button.isEnabled()) {
            fg = DISABLED_FG;
        } else if (!button.isContentAreaFilled()) {
            // 无底色文字按钮：直接保证前景与父容器背景有足够对比度
            if (relativeLuminance(fg) > 0.6) {
                fg = DARK_TEXT;
            }
        } else {
            // WCAG 对比度兜底：若背景与前景对比度低于 4.5，则按背景明暗强制选深字或白字
            Color effectiveBg = effectiveFillColor(button, base);
            double ratio = contrastRatio(effectiveBg, fg);
            if (ratio < 4.5) {
                double whiteRatio = contrastRatio(effectiveBg, Color.WHITE);
                double darkRatio = contrastRatio(effectiveBg, DARK_TEXT);
                fg = whiteRatio >= darkRatio ? Color.WHITE : DARK_TEXT;
            }
        }

        Insets in = button.getInsets();
        int availX0 = in.left;
        int availX1 = button.getWidth() - in.right;
        int availY0 = in.top;
        int availY1 = button.getHeight() - in.bottom;
        int availW = Math.max(0, availX1 - availX0);
        int availH = Math.max(0, availY1 - availY0);

        int iconW = icon != null ? icon.getIconWidth() : 0;
        int iconH = icon != null ? icon.getIconHeight() : 0;
        boolean hasText = text != null && !text.isEmpty();
        int textW = hasText ? fm.stringWidth(text) : 0;
        int gap = (icon != null && hasText) ? Math.max(4, button.getIconTextGap()) : 0;
        int totalW = iconW + gap + textW;

        int align = button.getHorizontalAlignment();
        int startX;
        if (align == SwingConstants.LEFT) {
            startX = availX0 + 2;
        } else if (align == SwingConstants.RIGHT) {
            startX = availX1 - totalW - 2;
        } else {
            startX = availX0 + (availW - totalW) / 2;
        }

        int pressOffset = (button.getModel().isPressed() && button.getModel().isArmed()) ? 1 : 0;
        if (icon != null) {
            int iconY = availY0 + (availH - iconH) / 2;
            icon.paintIcon(button, g2, startX, iconY);
        }
        if (hasText) {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
            g2.setColor(fg);
            int textX = startX + iconW + gap;
            int textY = availY0 + (availH - fm.getHeight()) / 2 + fm.getAscent() + pressOffset;
            g2.drawString(text, textX, textY);
        }
    }

    private Color effectiveFillColor(AbstractButton button, Color base) {
        if (!button.isEnabled()) return DISABLED_BG;
        boolean pressed = button.getModel().isPressed() && button.getModel().isArmed();
        boolean rollover = button.getModel().isRollover();
        boolean light = relativeLuminance(base) > 0.82;
        if (light) {
            if (pressed) return LIGHT_PRESSED_BG;
            if (rollover) return LIGHT_HOVER_BG;
            return base;
        }
        if (pressed) return scale(base, 0.80f);
        if (rollover) return blend(base, Color.WHITE, 0.04f);
        return base;
    }

    /** 计算 WCAG 2.1 对比度（1.0 ~ 21.0），>= 4.5 即满足正文可读标准。 */
    public static double contrastRatio(Color a, Color b) {
        double la = relativeLuminance(a);
        double lb = relativeLuminance(b);
        double lighter = Math.max(la, lb);
        double darker = Math.min(la, lb);
        return (lighter + 0.05) / (darker + 0.05);
    }

    /** WCAG 相对亮度（0.0 黑色 ~ 1.0 白色）。 */
    public static double relativeLuminance(Color c) {
        double r = srgbToLinear(c.getRed() / 255.0);
        double g = srgbToLinear(c.getGreen() / 255.0);
        double b = srgbToLinear(c.getBlue() / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double srgbToLinear(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static Color blend(Color a, Color b, float ratioB) {
        float ratioA = 1f - ratioB;
        int r = Math.round(a.getRed() * ratioA + b.getRed() * ratioB);
        int g = Math.round(a.getGreen() * ratioA + b.getGreen() * ratioB);
        int bl = Math.round(a.getBlue() * ratioA + b.getBlue() * ratioB);
        return new Color(clamp(r), clamp(g), clamp(bl));
    }

    private static Color scale(Color c, float factor) {
        int r = Math.round(c.getRed() * factor);
        int g = Math.round(c.getGreen() * factor);
        int b = Math.round(c.getBlue() * factor);
        return new Color(clamp(r), clamp(g), clamp(b));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        Dimension d = super.getPreferredSize(c);
        AbstractButton b = (AbstractButton) c;
        FontMetrics fm = b.getFontMetrics(b.getFont());
        String text = b.getText();
        Insets in = b.getInsets();
        int textW = text != null ? fm.stringWidth(text) : 0;
        int minW = textW + in.left + in.right + 24;
        int minH = Math.max(d.height, fm.getHeight() + in.top + in.bottom + 6);
        return new Dimension(Math.max(d.width, minW), minH);
    }

    /** 给使用本外观的按钮统一初始化属性（确保 setUI 不覆盖后续颜色字体）。 */
    public static void applyTo(JButton b, Color bg, Color fg) {
        b.setUI(new FlatButtonUI());
        b.setContentAreaFilled(true);
        b.setOpaque(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new Insets(2, 8, 2, 8));
        b.setBackground(bg);
        b.setForeground(fg);
    }
}
