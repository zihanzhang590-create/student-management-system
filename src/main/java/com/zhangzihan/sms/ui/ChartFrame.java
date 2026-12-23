package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.service.ReportService;
import com.zhangzihan.sms.service.StudentService;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * 柱状图窗口与可嵌入图表面板：支持单人四科成绩、多人对比、成绩分布直方图、班级科目均分。
 *
 * @author 张子涵
 */
public class ChartFrame extends JFrame {
    public static final String[] COURSE_NAMES = {"数学", "Java", "英语", "体育"};
    public static final Color[] PALETTE = {
            new Color(37, 99, 235), new Color(22, 163, 74), new Color(234, 88, 12), new Color(147, 51, 234),
            new Color(13, 148, 136), new Color(219, 39, 119), new Color(202, 138, 4), new Color(79, 70, 229),
            new Color(225, 29, 72), new Color(71, 85, 105)
    };

    public static class Series {
        public final String name;
        public final Color color;
        public final double[] values;

        public Series(String name, Color color, double[] values) {
            this.name = name;
            this.color = color;
            this.values = values;
        }
    }

    private final ChartPanel chartPanel;

    public ChartFrame(String title, String[] categories, Series[] series, String xLabel, String yLabel, String footnote) {
        super(title + " | 张子涵");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1100, 680);
        setLocationRelativeTo(null);
        chartPanel = new ChartPanel();
        chartPanel.setChart(title, categories, series, xLabel, yLabel, footnote);

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(UiTheme.BG);
        root.setBorder(UiTheme.padding(12, 12, 12, 12));
        root.add(chartPanel, BorderLayout.CENTER);
        JButton closeBtn = UiTheme.lightButton("关闭图表");
        closeBtn.addActionListener(e -> dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(closeBtn);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
    }

    public static void showSingleStudent(StudentService service, Student s) {
        List<Student> all = service.search("", StudentService.SEARCH_ALL);
        ReportService rs = service.getReportService();
        com.zhangzihan.sms.model.ScoreReport report = rs.buildReport(all, 0);
        int rank = rs.rankOf(all, s.getId());
        Series[] series = {
                new Series(s.getName() + " 的成绩", PALETTE[0], new double[]{s.getMathScore(), s.getJavaScore(), s.getEnglishScore(), s.getSportScore()}),
                new Series("班级平均成绩", PALETTE[1], report.getCourseAverages())
        };
        new ChartFrame(s.getName() + " 各科成绩柱状图（与班级均值对比）", COURSE_NAMES, series,
                "考试科目", "分数（满分100）",
                "学号：" + s.getId() + "    个人总分：" + Student.formatScore(s.getTotalScore())
                        + "    个人平均分：" + Student.formatScore(s.getAverageScore())
                        + "    班级排名：" + rank + " / " + all.size()).setVisible(true);
    }

    public static void showMultiStudentCompare(List<Student> students) {
        int limit = Math.min(students.size(), 8);
        Series[] series = new Series[limit];
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < limit; i++) {
            Student s = students.get(i);
            series[i] = new Series(s.getName() + "(" + s.getId().substring(Math.max(0, s.getId().length() - 4)) + ")",
                    PALETTE[i % PALETTE.length],
                    new double[]{s.getMathScore(), s.getJavaScore(), s.getEnglishScore(), s.getSportScore()});
            if (i > 0) names.append("、");
            names.append(s.getName());
        }
        new ChartFrame("多人各科成绩对比柱状图", COURSE_NAMES, series, "考试科目", "分数（满分100）",
                "对比学生（最多取前8人）：" + names).setVisible(true);
    }

    public static void showScoreHistogram(Component parent, List<Student> students, int courseIndex) {
        int[] bins = new int[10];
        for (Student s : students) {
            double v = courseIndex < 0 ? s.getAverageScore() : s.getScore(courseIndex);
            int b = (int) (v / 10.0);
            if (b < 0) b = 0;
            if (b > 9) b = 9;
            bins[b]++;
        }
        String[] cats = new String[10];
        for (int i = 0; i < 10; i++) cats[i] = i == 9 ? "90-100" : (i * 10) + "-" + (i * 10 + 9);
        String title = courseIndex < 0 ? "学生个人平均分分布直方图" : COURSE_NAMES[courseIndex] + " 单科成绩分布直方图";
        String label = courseIndex < 0 ? "个人平均分区间" : COURSE_NAMES[courseIndex] + " 成绩区间";
        new ChartFrame(title, cats, new Series[]{new Series("人数", PALETTE[3], toDouble(bins))},
                label, "学生人数（人）", "统计样本数：" + students.size() + " 人（正态分布测试数据可在“10万正态测试”页生成）").setVisible(true);
    }

    public static void showClassCourseAverages(StudentService service) {
        List<Student> all = service.search("", StudentService.SEARCH_ALL);
        com.zhangzihan.sms.model.ScoreReport report = service.getReportService().buildReport(all, 0);
        new ChartFrame("全班各科平均成绩柱状图", COURSE_NAMES,
                new Series[]{new Series("班级平均分", PALETTE[0], report.getCourseAverages())},
                "考试科目", "平均分数", "参考学生总数：" + all.size() + " 人    总成绩班级平均值：" + Student.formatScore(report.getTotalAverage())).setVisible(true);
    }

    private static double[] toDouble(int[] arr) {
        double[] r = new double[arr.length];
        for (int i = 0; i < arr.length; i++) r[i] = arr[i];
        return r;
    }

    /** 纯绘制面板，可独立嵌入 MainFrame 的标签页中。 */
    public static class ChartPanel extends JPanel {
        private String title = "";
        private String[] categories = new String[0];
        private Series[] series = new Series[0];
        private String xLabel = "";
        private String yLabel = "";
        private String footnote = "";

        public ChartPanel() {
            setBackground(Color.WHITE);
            setOpaque(true);
        }

        public void setChart(String title, String[] categories, Series[] series, String xLabel, String yLabel, String footnote) {
            this.title = title;
            this.categories = categories;
            this.series = series;
            this.xLabel = xLabel;
            this.yLabel = yLabel;
            this.footnote = footnote;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (categories == null || categories.length == 0 || series == null || series.length == 0) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(1, 1, w - 2, h - 2, 16, 16);
            g2.setColor(UiTheme.BORDER);
            g2.drawRoundRect(1, 1, w - 2, h - 2, 16, 16);

            FontMetrics fm;
            g2.setFont(UiTheme.font(Font.BOLD, 20));
            g2.setColor(UiTheme.NAVY);
            fm = g2.getFontMetrics();
            g2.drawString(title, (w - fm.stringWidth(title)) / 2, 34);

            g2.setFont(UiTheme.font(Font.PLAIN, 13));
            g2.setColor(UiTheme.TEXT_MUTED);
            if (footnote != null) fm = g2.getFontMetrics();
            if (footnote != null) g2.drawString(footnote, Math.max(30, (w - fm.stringWidth(footnote)) / 2), 58);

            // 图例
            int legendX = Math.max(70, w - legendWidth(g2) - 50);
            int legendY = 78;
            g2.setFont(UiTheme.font(Font.PLAIN, 12));
            for (Series s : series) {
                int sw = 14 + 6 + g2.getFontMetrics().stringWidth(s.name) + 18;
                if (legendX + sw > w - 30) {
                    legendX = 90;
                    legendY += 22;
                }
                g2.setColor(s.color);
                g2.fillRoundRect(legendX, legendY - 10, 14, 14, 4, 4);
                g2.setColor(UiTheme.TEXT_MAIN);
                g2.drawString(s.name, legendX + 20, legendY + 2);
                legendX += sw;
            }

            double maxVal = 0;
            for (Series s : series) {
                for (double v : s.values) maxVal = Math.max(maxVal, v);
            }
            boolean isCount = yLabel.contains("人") || yLabel.contains("人数");
            double axisMax = isCount ? niceCeiling(maxVal) : Math.max(100.0, niceCeiling(maxVal));
            if (axisMax <= 0) axisMax = 100;

            int left = 78;
            int right = 42;
            int top = Math.max(112, legendY + 30);
            int bottom = h - 80;
            int plotW = Math.max(100, w - left - right);
            int plotH = Math.max(80, bottom - top);

            // 网格线与 Y 轴刻度
            g2.setFont(UiTheme.font(Font.PLAIN, 11));
            int ticks = 5;
            for (int i = 0; i <= ticks; i++) {
                double val = axisMax * i / ticks;
                int y = bottom - (int) Math.round(plotH * i / (double) ticks);
                g2.setColor(i == 0 ? new Color(148, 163, 184) : new Color(226, 232, 240));
                if (i > 0) {
                    float[] dash = {4f, 4f};
                    g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
                } else {
                    g2.setStroke(new BasicStroke(1.2f));
                }
                g2.drawLine(left, y, left + plotW, y);
                g2.setColor(UiTheme.TEXT_MUTED);
                String label = isCount ? String.valueOf(Math.round(val)) : String.format(java.util.Locale.ROOT, "%.0f", val);
                g2.drawString(label, left - 12 - g2.getFontMetrics().stringWidth(label), y + 4);
            }

            // Y 轴标题
            g2.setFont(UiTheme.font(Font.BOLD, 12));
            g2.drawString(yLabel, 10, top - 10);

            // 柱状绘制
            int nGroups = categories.length;
            int nSeries = series.length;
            double groupSlot = plotW / (double) nGroups;
            double usableSlot = groupSlot * 0.72;
            double barW = usableSlot / nSeries;
            boolean drawValues = barW >= 26 || (barW >= 14 && nSeries <= 4);

            for (int i = 0; i < nGroups; i++) {
                double groupStart = left + i * groupSlot + (groupSlot - usableSlot) / 2;
                for (int j = 0; j < nSeries; j++) {
                    double v = series[j].values[i];
                    int bh = (int) Math.round(plotH * (v / axisMax));
                    if (bh < 1 && v > 0) bh = 1;
                    int bx = (int) Math.round(groupStart + j * barW);
                    int bw = Math.max(2, (int) Math.round(barW) - (nSeries > 1 ? 3 : 2));
                    int by = bottom - bh;

                    Color c = series[j].color;
                    GradientPaint gp = new GradientPaint(0, by, c.brighter(), 0, bottom, c.darker());
                    g2.setPaint(gp);
                    int arc = (int) Math.min(10, Math.min(bw, bh));
                    g2.fillRoundRect(bx, by, bw, Math.max(arc + 2, bh), arc, arc);
                    g2.fillRect(bx, by + arc, bw, Math.max(0, bh - arc));

                    if (drawValues) {
                        g2.setColor(c.darker());
                        g2.setFont(UiTheme.font(Font.BOLD, 10));
                        String valStr = isCount ? String.valueOf(Math.round(v)) : String.format(java.util.Locale.ROOT, "%.1f", v);
                        int tw = g2.getFontMetrics().stringWidth(valStr);
                        g2.drawString(valStr, (int) (bx + (bw - tw) / 2.0), by - 5);
                    }
                }
                g2.setColor(UiTheme.TEXT_MAIN);
                g2.setFont(UiTheme.font(Font.BOLD, 13));
                String cat = categories[i];
                int tw = g2.getFontMetrics().stringWidth(cat);
                int cx = (int) (left + (i + 0.5) * groupSlot);
                if (tw > groupSlot - 4) {
                    g2.setFont(UiTheme.font(Font.PLAIN, 11));
                    tw = g2.getFontMetrics().stringWidth(cat);
                }
                g2.drawString(cat, cx - tw / 2, bottom + 22);
            }

            // X 轴标题
            g2.setColor(UiTheme.TEXT_MUTED);
            g2.setFont(UiTheme.font(Font.PLAIN, 12));
            String xt = xLabel == null ? "" : xLabel;
            g2.drawString(xt, left + (plotW - g2.getFontMetrics().stringWidth(xt)) / 2, bottom + 46);
            g2.dispose();
        }

        private int legendWidth(Graphics2D g2) {
            Font old = g2.getFont();
            g2.setFont(UiTheme.font(Font.PLAIN, 12));
            int total = 0;
            for (Series s : series) total += 38 + g2.getFontMetrics().stringWidth(s.name);
            g2.setFont(old);
            return total;
        }

        private double niceCeiling(double v) {
            if (v <= 0) return 10;
            double base = Math.pow(10, Math.floor(Math.log10(v)));
            double scaled = v / base;
            double nice;
            if (scaled <= 1) nice = 1;
            else if (scaled <= 1.2) nice = 1.2;
            else if (scaled <= 1.5) nice = 1.5;
            else if (scaled <= 2) nice = 2;
            else if (scaled <= 2.5) nice = 2.5;
            else if (scaled <= 3) nice = 3;
            else if (scaled <= 4) nice = 4;
            else if (scaled <= 5) nice = 5;
            else if (scaled <= 6) nice = 6;
            else if (scaled <= 8) nice = 8;
            else nice = 10;
            return nice * base;
        }
    }
}
