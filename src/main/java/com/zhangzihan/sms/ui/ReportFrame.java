package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.ScoreReport;
import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.service.ReportService;
import com.zhangzihan.sms.service.StudentService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 学习情况报表窗口：学号、姓名、各科成绩与班级平均值、总成绩与班级总平均分，支持排序、筛选、导出 Excel。
 *
 * @author 张子涵
 */
public class ReportFrame extends JFrame {
    private final StudentService studentService;
    private final boolean adminMode;
    private final String boundStudentId;

    private final JComboBox<String> sortBox = new JComboBox<>(ReportService.SORT_MODES);
    private final JTextField filterField = new JTextField(12);
    private final DefaultTableModel model;
    private final JLabel statLabel = new JLabel();
    private final JLabel subStatLabel = new JLabel();
    private ScoreReport currentReport;
    private List<Student> currentFiltered = new ArrayList<>();

    public ReportFrame(StudentService studentService, User user) {
        super("学习情况报表 - " + (user.isAdmin() ? "班级总体报表" : "个人成绩报表") + " | 张子涵");
        this.studentService = studentService;
        this.adminMode = user.isAdmin();
        this.boundStudentId = user.getStudentId();

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1200, 720);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(UiTheme.BG);
        root.setBorder(UiTheme.padding(14, 16, 14, 16));

        root.add(buildTopPanel(), BorderLayout.NORTH);

        model = new DefaultTableModel(ScoreReport.headers(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        final JTable table = new JTable(model);
        table.setFont(UiTheme.font(Font.PLAIN, 13));
        table.setRowHeight(28);
        table.setGridColor(UiTheme.BORDER);
        table.getTableHeader().setFont(UiTheme.font(Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(30, 64, 175));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setShowVerticalLines(true);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(column >= 3 ? SwingConstants.RIGHT : SwingConstants.CENTER);
                boolean isSummary = row < model.getRowCount() && (String.valueOf(model.getValueAt(row, 2)).startsWith("班级") || String.valueOf(model.getValueAt(row, 2)).equals("全班平均值"));
                if (isSummary) {
                    setBackground(new Color(219, 234, 254));
                    setForeground(new Color(30, 64, 175));
                    setFont(UiTheme.font(Font.BOLD, 13));
                    setBorder(BorderFactory.createMatteBorder(2, 0, 2, 0, UiTheme.PRIMARY));
                } else {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    int topRank = -1;
                    try {
                        topRank = Integer.parseInt(String.valueOf(model.getValueAt(row, 0)));
                    } catch (Exception ignored) {
                    }
                    setForeground(topRank >= 1 && topRank <= 3 ? new Color(180, 83, 9) : UiTheme.TEXT_MAIN);
                    setFont(UiTheme.font(topRank >= 1 && topRank <= 3 ? Font.BOLD : Font.PLAIN, 13));
                    setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                }
                return this;
            }
        };

        int[] widths = {50, 115, 90, 70, 70, 70, 70, 90, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(8, 8, 8, 8)));
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(card, BorderLayout.CENTER);

        JPanel south = new JPanel(new GridLayout(2, 1, 0, 4));
        south.setBackground(Color.WHITE);
        south.setBorder(UiTheme.padding(10, 14, 10, 14));
        statLabel.setFont(UiTheme.font(Font.BOLD, 14));
        statLabel.setForeground(UiTheme.PRIMARY_DARK);
        subStatLabel.setFont(UiTheme.font(Font.PLAIN, 13));
        subStatLabel.setForeground(UiTheme.TEXT_MUTED);
        south.add(statLabel);
        south.add(subStatLabel);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        refreshTable();
    }

    private JPanel buildTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 8));
        panel.setBackground(Color.WHITE);
        panel.setBorder(UiTheme.padding(12, 14, 12, 14));

        JLabel title = new JLabel("学习情况报表（各科成绩 + 班级平均值 + 总成绩与班级总平均分）");
        title.setFont(UiTheme.font(Font.BOLD, 18));
        title.setForeground(UiTheme.NAVY);
        panel.add(title, BorderLayout.NORTH);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        bar.add(new JLabel("排序方式："));
        sortBox.setFont(UiTheme.font(Font.PLAIN, 13));
        bar.add(sortBox);

        if (adminMode) {
            bar.add(new JLabel("筛选姓名/学号："));
            bar.add(filterField);
        } else {
            bar.add(new JLabel("（学生端对比报表：将本人放在首行，末行展示全班各科平均值）"));
        }
        JButton refreshBtn = UiTheme.primaryButton("生成 / 刷新报表");
        JButton excelBtn = UiTheme.successButton("导出 Excel");
        JButton chartBtn = UiTheme.coloredButton("查看成绩分布图", new Color(124, 58, 237), Color.WHITE);
        JButton closeBtn = UiTheme.lightButton("关闭窗口");
        bar.add(refreshBtn);
        bar.add(excelBtn);
        bar.add(chartBtn);
        bar.add(closeBtn);

        refreshBtn.addActionListener(e -> refreshTable());
        sortBox.addActionListener(e -> refreshTable());
        filterField.addActionListener(e -> refreshTable());
        excelBtn.addActionListener(e -> ExportHelper.exportReport(this, currentReport, "学习情况报表"));
        chartBtn.addActionListener(e -> showDistribution());
        closeBtn.addActionListener(e -> dispose());

        panel.add(bar, BorderLayout.CENTER);
        return panel;
    }

    private void showDistribution() {
        List<Student> pool = studentService.search("", StudentService.SEARCH_ALL);
        if (pool.isEmpty()) return;
        ChartFrame.showScoreHistogram(this, pool, 0);
    }

    public void refreshTable() {
        List<Student> source;
        ScoreReport full;
        if (adminMode) {
            String kw = filterField.getText().trim();
            source = studentService.search(kw, StudentService.SEARCH_ALL);
            full = studentService.getReportService().buildReport(source, sortBox.getSelectedIndex());
            currentFiltered = new ArrayList<>(full.getRankedStudents());
        } else {
            List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
            ScoreReport classReport = studentService.getReportService().buildReport(all, 0);
            Student me = studentService.findById(boundStudentId);
            List<Student> onlyMe = new ArrayList<>();
            if (me != null) onlyMe.add(me);
            full = studentService.getReportService().buildReport(onlyMe, 0);
            // 在表尾附加一行全班平均值
            model.setColumnIdentifiers(ScoreReport.headers());
            model.setRowCount(0);
            for (String[] row : full.toTableRows(false)) model.addRow(row);
            double[] ca = classReport.getCourseAverages();
            model.addRow(new String[]{"—", "班级基准", "全班平均值",
                    Student.formatScore(ca[0]), Student.formatScore(ca[1]), Student.formatScore(ca[2]), Student.formatScore(ca[3]),
                    Student.formatScore(classReport.getTotalAverage()), Student.formatScore(classReport.getOverallAverage())});
            currentFiltered = all;
            statLabel.setText(String.format("我的平均：%.2f 分    |    班级平均：%.2f 分    |    班级排名：%d / %d",
                    me == null ? 0 : me.getAverageScore(), classReport.getOverallAverage(),
                    me == null ? 0 : serviceRank(all, boundStudentId), all.size()));
            subStatLabel.setText("说明：末行“全班平均值”为全班各科平均成绩、班级总成绩平均值与班级个人总均分，供横向对比参考。");
            return;
        }

        model.setColumnIdentifiers(ScoreReport.headers());
        model.setRowCount(0);
        for (String[] row : full.toTableRows(true)) model.addRow(row);

        statLabel.setText(String.format("统计人数：%d 人    |    数学均分：%.2f    Java均分：%.2f    英语均分：%.2f    体育均分：%.2f    |    班级总成绩平均值：%.2f",
                full.getStudentCount(), full.getCourseAverage(0), full.getCourseAverage(1), full.getCourseAverage(2), full.getCourseAverage(3), full.getTotalAverage()));
        subStatLabel.setText("说明：首行蓝底高亮“班级平均值”行展示各科平均成绩与班级总成绩平均值；其余行按所选方式排序，“总成绩”满分400，“个人平均分”满分100，均保留两位小数。");
    }

    private int serviceRank(List<Student> all, String id) {
        return studentService.getReportService().rankOf(all, id);
    }

    /** 学生个人成绩单弹窗（本人四科成绩、班级均值、差值、排名）。 */
    public static void showStudentScoreCard(Window owner, StudentService service, Student me) {
        List<Student> all = service.search("", StudentService.SEARCH_ALL);
        ScoreReport classReport = service.getReportService().buildReport(all, 0);
        int rank = service.getReportService().rankOf(all, me.getId());

        String[][] data = {
                {"数学", Student.formatScore(me.getMathScore()), Student.formatScore(classReport.getCourseAverage(0)), diff(me.getMathScore(), classReport.getCourseAverage(0))},
                {"Java", Student.formatScore(me.getJavaScore()), Student.formatScore(classReport.getCourseAverage(1)), diff(me.getJavaScore(), classReport.getCourseAverage(1))},
                {"英语", Student.formatScore(me.getEnglishScore()), Student.formatScore(classReport.getCourseAverage(2)), diff(me.getEnglishScore(), classReport.getCourseAverage(2))},
                {"体育", Student.formatScore(me.getSportScore()), Student.formatScore(classReport.getCourseAverage(3)), diff(me.getSportScore(), classReport.getCourseAverage(3))},
                {"总成绩 / 平均分", Student.formatScore(me.getTotalScore()) + " / " + Student.formatScore(me.getAverageScore()),
                        Student.formatScore(classReport.getTotalAverage()) + " / " + Student.formatScore(classReport.getOverallAverage()), "排名 " + rank + " / " + all.size()}
        };
        JDialog d = new JDialog(owner, "学生成绩查询 - " + me.getName(), Dialog.ModalityType.APPLICATION_MODAL);
        d.setSize(760, 480);
        d.setLocationRelativeTo(owner);
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBorder(UiTheme.padding(20, 24, 20, 24));
        p.setBackground(Color.WHITE);
        JLabel title = new JLabel(me.getName() + " 同学的成绩单（学号：" + me.getId() + "  |  班级：" + me.getClassName() + "）");
        title.setFont(UiTheme.font(Font.BOLD, 19));
        title.setForeground(UiTheme.PRIMARY_DARK);
        p.add(title, BorderLayout.NORTH);

        JTable t = new JTable(data, new String[]{"科目", "我的成绩", "班级平均值", "高于/低于均值"}) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        t.setFont(UiTheme.font(Font.PLAIN, 14));
        t.setRowHeight(32);
        t.getTableHeader().setFont(UiTheme.font(Font.BOLD, 14));
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < 4; i++) t.getColumnModel().getColumn(i).setCellRenderer(r);
        p.add(new JScrollPane(t), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        JButton chart = UiTheme.primaryButton("查看我的各科成绩柱状图");
        JButton export = UiTheme.successButton("导出成绩单");
        JButton ok = UiTheme.lightButton("关闭");
        chart.addActionListener(e -> ChartFrame.showSingleStudent(service, me));
        export.addActionListener(e -> {
            List<Student> only = new ArrayList<>();
            only.add(me);
            ExportHelper.exportStudents(d, only, "学生成绩单_" + me.getName() + "_" + me.getId());
        });
        ok.addActionListener(e -> d.dispose());
        bottom.add(chart);
        bottom.add(export);
        bottom.add(ok);
        p.add(bottom, BorderLayout.SOUTH);
        d.setContentPane(p);
        d.setVisible(true);
    }

    private static String diff(double mine, double avg) {
        double d = mine - avg;
        return (d >= 0 ? "+" : "") + Student.formatScore(d);
    }
}
