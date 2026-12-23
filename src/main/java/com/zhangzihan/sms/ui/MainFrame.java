package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.dao.StudentDao;
import com.zhangzihan.sms.model.ScoreReport;
import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.service.AuthService;
import com.zhangzihan.sms.service.DemoDataGenerator;
import com.zhangzihan.sms.service.ReportService;
import com.zhangzihan.sms.service.StudentService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 主界面：管理员端包含学生信息管理、学习情况报表、图表分析、10万正态测试四大模块；
 * 学生端提供个人成绩查询、与班级均值对比、个人成绩柱状图与成绩单导出。
 *
 * @author 张子涵
 */
public class MainFrame extends JFrame {
    private final User currentUser;
    private final AuthService authService;
    private final StudentService studentService;
    private final StudentDao studentDao;
    private final Runnable onLogout;

    private final JPanel cards = new JPanel(new CardLayout());
    private final JLabel pageTitleLabel = new JLabel();
    private final JLabel pageSubTitleLabel = new JLabel();
    private JButton activeNavButton = null;

    // 学生管理页状态
    private final JTextField searchField = new JTextField(14);
    private final JComboBox<String> searchModeBox = new JComboBox<>(new String[]{
            StudentService.SEARCH_ALL, StudentService.SEARCH_BY_ID, StudentService.SEARCH_BY_NAME});
    private final JComboBox<String> sortBox = new JComboBox<>(StudentService.SORT_OPTIONS);
    private final JComboBox<Integer> pageSizeBox = new JComboBox<>(new Integer[]{15, 20, 30, 50, 100, 1000, 50000});
    private int currentPage = 1;
    private List<Student> filteredList = new ArrayList<>();
    private DefaultTableModel studentTableModel;
    private JTable studentTable;
    private JLabel pageInfoLabel;
    private final JLabel[] statValues = new JLabel[4];

    // 报表页状态
    private DefaultTableModel reportTableModel;
    private final JComboBox<String> reportSortBox = new JComboBox<>(ReportService.SORT_MODES);
    private final JTextField reportFilterField = new JTextField(12);
    private JLabel reportSummaryLabel;
    private ScoreReport currentReport;

    // 图表页状态
    private ChartFrame.ChartPanel embeddedChart;
    private final JComboBox<String> histogramCourseBox = new JComboBox<>(new String[]{"个人平均分", "数学", "Java", "英语", "体育"});

    // 10 万测试页状态
    private final JSpinner countSpinner = new JSpinner(new SpinnerNumberModel(100000, 100, 1000000, 10000));
    private final JCheckBox appendCheck = new JCheckBox("追加生成（保留现有学生）", false);
    private final JCheckBox exportTextCheck = new JCheckBox("同时导出文本文件（TXT，10万人约20MB）", true);
    private JProgressBar progressBar;
    private JTextArea stressLog;
    private JButton startGenBtn;

    private static final String CARD_STUDENTS = "students";
    private static final String CARD_REPORT = "report";
    private static final String CARD_CHART = "chart";
    private static final String CARD_STRESS = "stress";
    private static final String CARD_MY = "my";
    private static final String CARD_MY_CHART = "mychart";

    public MainFrame(User user, AuthService authService, StudentService studentService, StudentDao studentDao, Runnable onLogout) {
        super("学生管理系统 - " + (user.isAdmin() ? "教师/管理员端" : "学生端") + " | 作者：张子涵");
        this.currentUser = user;
        this.authService = authService;
        this.studentService = studentService;
        this.studentDao = studentDao;
        this.onLogout = onLogout;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1380, 860);
        setMinimumSize(new Dimension(1200, 780));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG);
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(UiTheme.BG);
        right.add(buildHeader(), BorderLayout.NORTH);
        right.add(buildCards(), BorderLayout.CENTER);

        root.add(right, BorderLayout.CENTER);
        setContentPane(root);

        if (user.isAdmin()) {
            showCard(CARD_STUDENTS, "学生信息管理", "增删改查 · 学号自动生成且不可修改 · 姓名模糊查询 · 同名一起显示 · 分课程成绩录入");
            refreshStudentTable();
        } else {
            showCard(CARD_MY, "我的成绩总览", "查看个人各科成绩、与全班平均值横向对比，支持导出个人成绩单与查看柱状图");
        }
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setBackground(UiTheme.NAVY);
        side.setPreferredSize(new Dimension(224, 800));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(UiTheme.padding(26, 16, 20, 16));

        JLabel logo = new JLabel("学生管理系统");
        logo.setFont(UiTheme.font(Font.BOLD, 22));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Student Management System");
        sub.setFont(UiTheme.font(Font.PLAIN, 12));
        sub.setForeground(new Color(148, 163, 184));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel authorTag = new JLabel("JAVA 期末课设 · 张子涵");
        authorTag.setFont(UiTheme.font(Font.BOLD, 12));
        authorTag.setForeground(new Color(147, 197, 253));
        authorTag.setAlignmentX(Component.LEFT_ALIGNMENT);

        side.add(logo);
        side.add(Box.createVerticalStrut(6));
        side.add(sub);
        side.add(Box.createVerticalStrut(10));
        side.add(authorTag);
        side.add(Box.createVerticalStrut(26));

        if (currentUser.isAdmin()) {
            JButton b1 = navButton("学生信息管理", CARD_STUDENTS);
            JButton b2 = navButton("学习情况报表", CARD_REPORT);
            JButton b3 = navButton("成绩图表分析", CARD_CHART);
            JButton b4 = navButton("10万正态测试", CARD_STRESS);
            side.add(b1);
            side.add(Box.createVerticalStrut(8));
            side.add(b2);
            side.add(Box.createVerticalStrut(8));
            side.add(b3);
            side.add(Box.createVerticalStrut(8));
            side.add(b4);
            activeNavButton = b1;
            markActive(b1);
        } else {
            JButton b1 = navButton("我的成绩总览", CARD_MY);
            JButton b2 = navButton("我的成绩柱状图", CARD_MY_CHART);
            side.add(b1);
            side.add(Box.createVerticalStrut(8));
            side.add(b2);
            activeNavButton = b1;
            markActive(b1);
        }

        side.add(Box.createVerticalGlue());

        JButton pwdBtn = navButton("修改登录密码", "__pwd");
        JButton outBtn = navButton("注销重新登录", "__logout");
        side.add(pwdBtn);
        side.add(Box.createVerticalStrut(8));
        side.add(outBtn);

        return side;
    }

    private JButton navButton(String text, final String key) {
        JButton b = new JButton("    " + text);
        b.setFont(UiTheme.font(Font.BOLD, 14));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setForeground(new Color(226, 232, 240));
        b.setBackground(UiTheme.NAVY);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(UiTheme.padding(12, 14, 12, 12));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> {
            if ("__pwd".equals(key)) {
                showChangePasswordDialog();
            } else if ("__logout".equals(key)) {
                int c = JOptionPane.showConfirmDialog(this, "确定注销当前账号并返回登录界面吗？", "注销确认",
                        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (c == JOptionPane.YES_OPTION) {
                    dispose();
                    if (onLogout != null) onLogout.run();
                }
            } else {
                showCard(key, text, subtitleForKey(key));
            }
        });
        return b;
    }

    private String subtitleForKey(String key) {
        if (CARD_REPORT.equals(key)) return "各科成绩与班级平均值对比 · 按平均分/总分/单科排序 · 流式导出 Excel";
        if (CARD_CHART.equals(key)) return "班级科目均分柱状图 · 成绩分布直方图 · 单人/多人对比";
        if (CARD_STRESS.equals(key)) return "Box-Muller 正态分布（均值 80、标准差 8）· 学号唯一递增 · 导出测试文本";
        if (CARD_MY_CHART.equals(key)) return "个人四科成绩与班级平均成绩对比柱状图";
        return "学生信息增删改查与成绩录入";
    }

    private void showCard(String key, String title, String subtitle) {
        CardLayout cl = (CardLayout) cards.getLayout();
        cl.show(cards, key);
        pageTitleLabel.setText(title);
        pageSubTitleLabel.setText(subtitle);
        if (CARD_STUDENTS.equals(key)) refreshStudentTable();
        if (CARD_REPORT.equals(key)) refreshEmbeddedReport();
        if (CARD_CHART.equals(key)) refreshEmbeddedChart();
        if (CARD_MY_CHART.equals(key)) refreshStudentChart();
        if (CARD_MY.equals(key)) refreshStudentSelfPanel();
    }

    private void markActive(JButton b) {
        if (b.getParent() != null) {
            for (Component c : b.getParent().getComponents()) {
                if (c instanceof JButton && ((JButton) c).getBackground().equals(new Color(30, 64, 175))) {
                    c.setBackground(UiTheme.NAVY);
                    c.setForeground(new Color(226, 232, 240));
                }
            }
        }
        b.setBackground(new Color(30, 64, 175));
        b.setForeground(Color.WHITE);
        activeNavButton = b;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER), UiTheme.padding(14, 22, 12, 22)));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 4));
        titles.setOpaque(false);
        pageTitleLabel.setFont(UiTheme.font(Font.BOLD, 22));
        pageTitleLabel.setForeground(UiTheme.NAVY);
        pageSubTitleLabel.setFont(UiTheme.font(Font.PLAIN, 13));
        pageSubTitleLabel.setForeground(UiTheme.TEXT_MUTED);
        titles.add(pageTitleLabel);
        titles.add(pageSubTitleLabel);
        header.add(titles, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        right.setOpaque(false);
        JLabel userBadge = new JLabel("当前用户：" + currentUser.getDisplayName() + "（" + (currentUser.isAdmin() ? "管理员" : "学生") + "）");
        userBadge.setFont(UiTheme.font(Font.BOLD, 13));
        userBadge.setForeground(UiTheme.PRIMARY_DARK);
        userBadge.setOpaque(true);
        userBadge.setBackground(new Color(239, 246, 255));
        userBadge.setBorder(UiTheme.padding(6, 12, 6, 12));
        right.add(userBadge);

        JButton refreshAll = UiTheme.lightButton("刷新数据");
        refreshAll.addActionListener(e -> {
            showCard(currentVisibleCard(), pageTitleLabel.getText(), pageSubTitleLabel.getText());
            if (CARD_MY.equals(currentVisibleCard())) refreshStudentSelfPanel();
        });
        right.add(refreshAll);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private String currentVisibleCard() {
        if (studentTable != null && cards.getComponent(0) != null && studentTable.isVisible()) return CARD_STUDENTS;
        // 直接遍历子面板可见性
        for (int i = 0; i < cards.getComponentCount(); i++) {
            if (cards.getComponent(i).isVisible()) {
                Object name = ((JComponent) cards.getComponent(i)).getClientProperty("cardKey");
                if (name != null) return String.valueOf(name);
            }
        }
        return currentUser.isAdmin() ? CARD_STUDENTS : CARD_MY;
    }

    private JPanel buildCards() {
        cards.setOpaque(false);
        if (currentUser.isAdmin()) {
            cards.add(tagged(buildStudentManagePanel(), CARD_STUDENTS), CARD_STUDENTS);
            cards.add(tagged(buildReportPanel(), CARD_REPORT), CARD_REPORT);
            cards.add(tagged(buildChartPanel(), CARD_CHART), CARD_CHART);
            cards.add(tagged(buildStressPanel(), CARD_STRESS), CARD_STRESS);
        } else {
            cards.add(tagged(buildStudentSelfPanel(), CARD_MY), CARD_MY);
            embeddedChart = new ChartFrame.ChartPanel();
            JPanel p = new JPanel(new BorderLayout(0, 10));
            p.setOpaque(false);
            p.setBorder(UiTheme.padding(6, 18, 18, 18));
            p.add(embeddedChart, BorderLayout.CENTER);
            cards.add(tagged(p, CARD_MY_CHART), CARD_MY_CHART);
        }
        return cards;
    }

    private JPanel tagged(JPanel p, String key) {
        p.putClientProperty("cardKey", key);
        return p;
    }

    // ==================== 1. 学生信息管理 ====================

    private JPanel buildStudentManagePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setOpaque(false);
        panel.setBorder(UiTheme.padding(14, 18, 16, 18));

        // KPI 卡片
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.setPreferredSize(new Dimension(0, 86));
        String[] names = {"学生总人数", "个人平均分均值", "平均及格率（均分≥60）", "数学 / Java 班均分"};
        String[] accents = {"#2563eb", "#16a34a", "#d97706", "#7c3aed"};
        for (int i = 0; i < 4; i++) {
            JPanel card = new JPanel(new BorderLayout(0, 6));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(3, 0, 0, 0, Color.decode(accents[i])),
                    UiTheme.padding(12, 16, 10, 16)));
            JLabel l = new JLabel(names[i]);
            l.setFont(UiTheme.font(Font.PLAIN, 13));
            l.setForeground(UiTheme.TEXT_MUTED);
            statValues[i] = new JLabel("--");
            statValues[i].setFont(UiTheme.font(Font.BOLD, 24));
            statValues[i].setForeground(UiTheme.TEXT_MAIN);
            card.add(l, BorderLayout.NORTH);
            card.add(statValues[i], BorderLayout.CENTER);
            kpis.add(card);
        }
        panel.add(kpis, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setOpaque(false);

        JPanel toolbarCard = new JPanel(new GridLayout(2, 1, 0, 8));
        toolbarCard.setBackground(Color.WHITE);
        toolbarCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(10, 12, 10, 12)));

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.setOpaque(false);
        searchRow.add(new JLabel("查询方式："));
        searchRow.add(searchModeBox);
        searchRow.add(new JLabel("关键字："));
        searchField.setToolTipText("输入学号精确查找，或输入姓名任意片段进行模糊查询（同名一起显示）");
        searchRow.add(searchField);
        JButton queryBtn = UiTheme.primaryButton("查询 / 搜索");
        JButton resetBtn = UiTheme.lightButton("重置列表");
        searchRow.add(queryBtn);
        searchRow.add(resetBtn);
        searchRow.add(new JLabel("排序："));
        searchRow.add(sortBox);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actionRow.setOpaque(false);
        JButton addBtn = UiTheme.successButton("＋ 添加学生");
        JButton editBtn = UiTheme.primaryButton("修改信息");
        JButton scoreBtn = UiTheme.warningButton("分科录入成绩");
        JButton queryIdBtn = UiTheme.coloredButton("学号查成绩", new Color(13, 148, 136), Color.WHITE);
        JButton delBtn = UiTheme.dangerButton("删除选中");
        JButton chartBtn = UiTheme.coloredButton("单人成绩柱状图", new Color(124, 58, 237), Color.WHITE);
        JButton compareBtn = UiTheme.coloredButton("多人对比图", new Color(2, 132, 199), Color.WHITE);
        JButton exportBtn = UiTheme.lightButton("导出当前筛选 Excel");
        actionRow.add(addBtn);
        actionRow.add(editBtn);
        actionRow.add(scoreBtn);
        actionRow.add(queryIdBtn);
        actionRow.add(delBtn);
        actionRow.add(chartBtn);
        actionRow.add(compareBtn);
        actionRow.add(exportBtn);

        toolbarCard.add(searchRow);
        toolbarCard.add(actionRow);
        center.add(toolbarCard, BorderLayout.NORTH);

        studentTableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        studentTable = new JTable(studentTableModel);
        studentTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        studentTable.setFont(UiTheme.font(Font.PLAIN, 13));
        studentTable.setRowHeight(28);
        studentTable.setGridColor(UiTheme.BORDER);
        studentTable.getTableHeader().setFont(UiTheme.font(Font.BOLD, 13));
        studentTable.getTableHeader().setBackground(new Color(30, 64, 175));
        studentTable.getTableHeader().setForeground(Color.WHITE);
        studentTable.getTableHeader().setPreferredSize(new Dimension(0, 34));
        studentTable.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        studentTable.setShowVerticalLines(true);

        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(column == 2 || column == 3 || column == 4 ? SwingConstants.CENTER : (column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT));
                if (!isSelected) {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    setForeground(UiTheme.TEXT_MAIN);
                } else {
                    setBackground(new Color(219, 234, 254));
                    setForeground(UiTheme.PRIMARY_DARK);
                }
                return this;
            }
        };
        String[] cols = {"学号", "姓名", "性别", "出生日期", "班级", "数学", "Java", "英语", "体育", "总成绩", "个人平均分"};
        int[] widths = {115, 85, 50, 98, 105, 65, 65, 65, 65, 80, 95};
        studentTableModel.setColumnIdentifiers(cols);
        for (int i = 0; i < cols.length; i++) {
            studentTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            studentTable.getColumnModel().getColumn(i).setCellRenderer(r);
        }

        // 右键菜单与双击编辑
        JPopupMenu popup = new JPopupMenu();
        JMenuItem miEdit = new JMenuItem("修改该学生信息");
        JMenuItem miScore = new JMenuItem("录入 / 修改该生成绩");
        JMenuItem miChart = new JMenuItem("查看该生成绩柱状图");
        miEdit.addActionListener(e -> editSelectedStudent());
        miScore.addActionListener(e -> openScoreDialog(false));
        miChart.addActionListener(e -> showSelectedSingleChart());
        popup.add(miEdit);
        popup.add(miScore);
        popup.add(miChart);

        studentTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int row = studentTable.rowAtPoint(e.getPoint());
                if (row >= 0 && !studentTable.isRowSelected(row)) studentTable.setRowSelectionInterval(row, row);
                if (e.getButton() == MouseEvent.BUTTON3) popup.show(studentTable, e.getX(), e.getY());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) editSelectedStudent();
            }
        });

        JPanel tableCard = new JPanel(new BorderLayout(0, 8));
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(8, 8, 8, 8)));
        tableCard.add(new JScrollPane(studentTable), BorderLayout.CENTER);

        JPanel pageBar = new JPanel(new BorderLayout());
        pageBar.setOpaque(false);
        pageInfoLabel = new JLabel("第 1 / 1 页");
        pageInfoLabel.setFont(UiTheme.font(Font.BOLD, 12));
        pageInfoLabel.setForeground(UiTheme.PRIMARY_DARK);
        JPanel pageBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pageBtns.setOpaque(false);
        JButton firstBtn = UiTheme.lightButton("首页");
        JButton prevBtn = UiTheme.lightButton("上一页");
        JButton nextBtn = UiTheme.lightButton("下一页");
        JButton lastBtn = UiTheme.lightButton("末页");
        firstBtn.addActionListener(e -> { currentPage = 1; refreshStudentTable(false); });
        prevBtn.addActionListener(e -> { currentPage--; refreshStudentTable(false); });
        nextBtn.addActionListener(e -> { currentPage++; refreshStudentTable(false); });
        lastBtn.addActionListener(e -> { currentPage = Integer.MAX_VALUE; refreshStudentTable(false); });
        pageSizeBox.addActionListener(e -> { currentPage = 1; refreshStudentTable(false); });
        sortBox.addActionListener(e -> { currentPage = 1; refreshStudentTable(false); });
        pageBtns.add(new JLabel("每页："));
        pageBtns.add(pageSizeBox);
        pageBtns.add(firstBtn);
        pageBtns.add(prevBtn);
        pageBtns.add(nextBtn);
        pageBtns.add(lastBtn);

        JPanel leftP = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftP.setOpaque(false);
        leftP.add(pageInfoLabel);
        pageBar.add(leftP, BorderLayout.WEST);
        pageBar.add(pageBtns, BorderLayout.EAST);
        tableCard.add(pageBar, BorderLayout.SOUTH);
        center.add(tableCard, BorderLayout.CENTER);

        panel.add(center, BorderLayout.CENTER);

        // 事件
        queryBtn.addActionListener(e -> {
            currentPage = 1;
            refreshStudentTable(true);
        });
        searchField.addActionListener(e -> {
            currentPage = 1;
            refreshStudentTable(true);
        });
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            searchModeBox.setSelectedIndex(0);
            currentPage = 1;
            refreshStudentTable(false);
        });
        addBtn.addActionListener(e -> openAddDialog());
        editBtn.addActionListener(e -> editSelectedStudent());
        scoreBtn.addActionListener(e -> openScoreDialog(true));
        queryIdBtn.addActionListener(e -> queryStudentByIdPrompt());
        delBtn.addActionListener(e -> deleteSelectedStudents());
        chartBtn.addActionListener(e -> showSelectedSingleChart());
        compareBtn.addActionListener(e -> {
            List<String> ids = selectedIds();
            List<Student> list = new ArrayList<>();
            for (String id : ids) {
                Student s = studentService.findById(id);
                if (s != null) list.add(s);
            }
            if (list.isEmpty() && !filteredList.isEmpty()) list.addAll(filteredList.subList(0, Math.min(4, filteredList.size())));
            if (list.isEmpty()) {
                UiTheme.warn(this, "请先选择学生（或在表格中勾选多人）再进行对比！");
                return;
            }
            ChartFrame.showMultiStudentCompare(list);
        });
        exportBtn.addActionListener(e -> ExportHelper.exportStudents(this, filteredList, "学生信息筛选列表"));

        return panel;
    }

    public void refreshStudentTable() {
        refreshStudentTable(false);
    }

    public void refreshStudentTable(boolean notifyIfEmpty) {
        if (studentTableModel == null) return;
        String kw = searchField.getText().trim();
        String mode = String.valueOf(searchModeBox.getSelectedItem());
        filteredList = new ArrayList<>(studentService.search(kw, mode));
        String sortStr = String.valueOf(sortBox.getSelectedItem());
        int sortIdx = 0;
        for (int i = 0; i < StudentService.SORT_OPTIONS.length; i++) {
            if (StudentService.SORT_OPTIONS[i].equals(sortStr)) sortIdx = i;
        }
        studentService.sortStudents(filteredList, sortIdx);

        int pageSize = (Integer) pageSizeBox.getSelectedItem();
        int totalPages = studentService.totalPages(filteredList.size(), pageSize);
        currentPage = Math.max(1, Math.min(currentPage, totalPages));
        List<Student> pageRows = studentService.page(filteredList, currentPage, pageSize);

        studentTableModel.setRowCount(0);
        for (Student s : pageRows) {
            studentTableModel.addRow(new Object[]{
                    s.getId(), s.getName(), s.getGender(), s.getBirthDate(), s.getClassName(),
                    Student.formatScore(s.getMathScore()), Student.formatScore(s.getJavaScore()),
                    Student.formatScore(s.getEnglishScore()), Student.formatScore(s.getSportScore()),
                    Student.formatScore(s.getTotalScore()), Student.formatScore(s.getAverageScore())
            });
        }
        pageInfoLabel.setText(String.format("共 %d 条匹配记录（全部库中共 %d 人）   第 %d / %d 页   当前页 %d 人",
                filteredList.size(), studentDao.count(), currentPage, totalPages, pageRows.size()));

        // KPI
        List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
        StudentService.ClassStats st = studentService.computeStats(all);
        statValues[0].setText(String.format("%,d 人", st.totalStudents));
        statValues[1].setText(Student.formatScore(st.meanAverage) + " 分");
        statValues[2].setText(Student.formatScore(st.passRatePercent) + " %");
        statValues[3].setText(Student.formatScore(st.courseAverages[0]) + " / " + Student.formatScore(st.courseAverages[1]));

        if (notifyIfEmpty && filteredList.isEmpty() && !kw.isEmpty()) {
            if (mode.equals(StudentService.SEARCH_BY_NAME)) {
                JOptionPane.showMessageDialog(this, "未查询到姓名中包含“" + kw + "”的学生！（同名或相近姓名会一起显示，请检查输入）",
                        "查询结果为空", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "系统中不存在学号为“" + kw + "”的学生！请核对学号是否正确。",
                        "未找到该学号", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private List<String> selectedIds() {
        List<String> ids = new ArrayList<>();
        int[] rows = studentTable.getSelectedRows();
        for (int r : rows) ids.add(String.valueOf(studentTableModel.getValueAt(r, 0)));
        return ids;
    }

    private void openAddDialog() {
        StudentEditDialog d = new StudentEditDialog(this, studentService, null);
        d.setVisible(true);
        refreshStudentTable();
    }

    private void editSelectedStudent() {
        List<String> ids = selectedIds();
        if (ids.isEmpty()) {
            UiTheme.warn(this, "请先在表格中选择要修改的学生（可双击某一行直接修改）。");
            return;
        }
        Student s = studentService.findById(ids.get(0));
        if (s == null) {
            UiTheme.warn(this, "该学生已被删除。");
            refreshStudentTable();
            return;
        }
        StudentEditDialog d = new StudentEditDialog(this, studentService, s);
        d.setVisible(true);
        refreshStudentTable();
    }

    private void openScoreDialog(boolean allowMulti) {
        List<String> ids = selectedIds();
        if (ids.isEmpty()) {
            String typed = searchField.getText().trim();
            if (!typed.isEmpty()) {
                Student s = studentService.findById(typed);
                if (s != null) ids.add(s.getId());
            }
        }
        ScoreEditDialog d = new ScoreEditDialog(this, studentService, allowMulti ? ids : (ids.isEmpty() ? new ArrayList<String>() : ids.subList(0, 1)));
        d.setVisible(true);
        refreshStudentTable();
    }

    private void queryStudentByIdPrompt() {
        String input = JOptionPane.showInputDialog(this, "请输入要查询成绩的学号：",
                searchField.getText().trim().isEmpty() ? (studentTable.getSelectedRow() >= 0 ? String.valueOf(studentTableModel.getValueAt(studentTable.getSelectedRow(), 0)) : "") : searchField.getText().trim());
        if (input == null) return;
        input = input.trim();
        if (input.isEmpty()) {
            UiTheme.warn(this, "学号不能为空。");
            return;
        }
        Student s = studentService.findById(input);
        if (s == null) {
            JOptionPane.showMessageDialog(this, "不存在学号为 “" + input + "” 的学生！请核对学号后再试。",
                    "查询失败", JOptionPane.WARNING_MESSAGE);
        } else {
            ReportFrame.showStudentScoreCard(this, studentService, s);
        }
    }

    private void deleteSelectedStudents() {
        final List<String> ids = selectedIds();
        if (ids.isEmpty()) {
            UiTheme.warn(this, "请先选择要删除的学生。");
            return;
        }
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < Math.min(5, ids.size()); i++) {
            Student s = studentService.findById(ids.get(i));
            if (s != null) names.append(s.getName()).append("（").append(s.getId()).append("） ");
        }
        if (ids.size() > 5) names.append("等 ").append(ids.size()).append(" 人");
        int c = JOptionPane.showConfirmDialog(this,
                "确定要删除以下学生及其全部成绩吗？此操作不可撤销（学号删除后也不会被重复分配）。\n" + names,
                "确认删除学生", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (c == JOptionPane.YES_OPTION) {
            studentService.deleteStudents(ids);
            UiTheme.info(this, "成功删除 " + ids.size() + " 名学生记录。");
            refreshStudentTable();
        }
    }

    private void showSelectedSingleChart() {
        List<String> ids = selectedIds();
        Student s = null;
        if (!ids.isEmpty()) s = studentService.findById(ids.get(0));
        if (s == null && !filteredList.isEmpty()) s = filteredList.get(0);
        if (s == null) {
            UiTheme.warn(this, "当前没有学生可生成柱状图。");
            return;
        }
        ChartFrame.showSingleStudent(studentService, s);
    }

    // ==================== 2. 学习情况报表（内嵌标签页） ====================

    private JPanel buildReportPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setOpaque(false);
        p.setBorder(UiTheme.padding(14, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout(10, 8));
        top.setBackground(Color.WHITE);
        top.setBorder(UiTheme.padding(12, 14, 12, 14));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row1.setOpaque(false);
        row1.add(new JLabel("排序方式："));
        row1.add(reportSortBox);
        row1.add(new JLabel("筛选姓名/学号："));
        row1.add(reportFilterField);
        JButton genBtn = UiTheme.primaryButton("生成 / 刷新报表");
        JButton exportBtn = UiTheme.successButton("导出 Excel 报表");
        JButton popBtn = UiTheme.lightButton("独立窗口打开");
        row1.add(genBtn);
        row1.add(exportBtn);
        row1.add(popBtn);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row2.setOpaque(false);
        JButton distBtn = UiTheme.coloredButton("成绩分布直方图", new Color(124, 58, 237), Color.WHITE);
        JButton avgChartBtn = UiTheme.coloredButton("各科班级平均分柱状图", new Color(2, 132, 199), Color.WHITE);
        row2.add(distBtn);
        row2.add(avgChartBtn);

        top.add(row1, BorderLayout.CENTER);
        top.add(row2, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);

        reportTableModel = new DefaultTableModel(ScoreReport.headers(), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable t = new JTable(reportTableModel);
        t.setFont(UiTheme.font(Font.PLAIN, 13));
        t.setRowHeight(28);
        t.getTableHeader().setFont(UiTheme.font(Font.BOLD, 13));
        t.getTableHeader().setBackground(new Color(30, 64, 175));
        t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setPreferredSize(new Dimension(0, 34));
        DefaultTableCellRenderer rr = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(column >= 3 ? SwingConstants.RIGHT : SwingConstants.CENTER);
                boolean summary = row < reportTableModel.getRowCount() && String.valueOf(reportTableModel.getValueAt(row, 2)).startsWith("班级");
                if (summary) {
                    setBackground(new Color(219, 234, 254));
                    setForeground(new Color(30, 64, 175));
                    setFont(UiTheme.font(Font.BOLD, 13));
                    setBorder(BorderFactory.createMatteBorder(2, 0, 2, 0, UiTheme.PRIMARY));
                } else {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    setForeground(UiTheme.TEXT_MAIN);
                    setFont(UiTheme.font(column == 0 ? Font.BOLD : Font.PLAIN, 13));
                }
                return this;
            }
        };
        for (int i = 0; i < reportTableModel.getColumnCount(); i++) t.getColumnModel().getColumn(i).setCellRenderer(rr);

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(8, 8, 8, 8)));
        card.add(new JScrollPane(t), BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);

        reportSummaryLabel = new JLabel();
        reportSummaryLabel.setFont(UiTheme.font(Font.BOLD, 14));
        reportSummaryLabel.setForeground(UiTheme.PRIMARY_DARK);
        reportSummaryLabel.setOpaque(true);
        reportSummaryLabel.setBackground(Color.WHITE);
        reportSummaryLabel.setBorder(UiTheme.padding(12, 16, 12, 16));
        p.add(reportSummaryLabel, BorderLayout.SOUTH);

        genBtn.addActionListener(e -> refreshEmbeddedReport());
        reportSortBox.addActionListener(e -> refreshEmbeddedReport());
        reportFilterField.addActionListener(e -> refreshEmbeddedReport());
        exportBtn.addActionListener(e -> ExportHelper.exportReport(this, currentReport, "学习情况报表"));
        popBtn.addActionListener(e -> new ReportFrame(studentService, currentUser).setVisible(true));
        distBtn.addActionListener(e -> ChartFrame.showScoreHistogram(this, studentService.search("", StudentService.SEARCH_ALL), -1));
        avgChartBtn.addActionListener(e -> ChartFrame.showClassCourseAverages(studentService));
        return p;
    }

    private void refreshEmbeddedReport() {
        if (reportTableModel == null) return;
        List<Student> list = studentService.search(reportFilterField.getText().trim(), StudentService.SEARCH_ALL);
        currentReport = studentService.getReportService().buildReport(list, reportSortBox.getSelectedIndex());
        reportTableModel.setRowCount(0);
        for (String[] row : currentReport.toTableRows(true)) reportTableModel.addRow(row);
        reportSummaryLabel.setText(String.format("   统计人数：%d 人   |   数学均值 %.2f   Java均值 %.2f   英语均值 %.2f   体育均值 %.2f   |   班级总成绩平均值：%.2f   个人平均分总均值：%.2f",
                currentReport.getStudentCount(), currentReport.getCourseAverage(0), currentReport.getCourseAverage(1),
                currentReport.getCourseAverage(2), currentReport.getCourseAverage(3), currentReport.getTotalAverage(), currentReport.getOverallAverage()));
    }

    // ==================== 3. 图表分析 ====================

    private JPanel buildChartPanel() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setOpaque(false);
        p.setBorder(UiTheme.padding(14, 18, 16, 18));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        top.setBackground(Color.WHITE);
        top.setBorder(UiTheme.padding(8, 12, 8, 12));
        JButton avgBtn = UiTheme.primaryButton("班级四科平均分柱状图");
        JButton distBtn = UiTheme.coloredButton("成绩分布直方图", new Color(124, 58, 237), Color.WHITE);
        top.add(avgBtn);
        top.add(new JLabel("科目："));
        top.add(histogramCourseBox);
        top.add(distBtn);

        embeddedChart = new ChartFrame.ChartPanel();
        avgBtn.addActionListener(e -> {
            List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
            ScoreReport r = studentService.getReportService().buildReport(all, 0);
            embeddedChart.setChart("全班各科平均成绩柱状图", ChartFrame.COURSE_NAMES,
                    new ChartFrame.Series[]{new ChartFrame.Series("班级平均分", ChartFrame.PALETTE[0], r.getCourseAverages())},
                    "考试科目", "平均分数（满分100）", "当前统计学生总数：" + all.size() + " 人    班级总成绩平均值：" + Student.formatScore(r.getTotalAverage()));
        });
        distBtn.addActionListener(e -> updateEmbeddedHistogram());

        p.add(top, BorderLayout.NORTH);
        p.add(embeddedChart, BorderLayout.CENTER);
        return p;
    }

    private void refreshEmbeddedChart() {
        if (embeddedChart == null) return;
        List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
        ScoreReport r = studentService.getReportService().buildReport(all, 0);
        embeddedChart.setChart("全班各科平均成绩柱状图", ChartFrame.COURSE_NAMES,
                new ChartFrame.Series[]{new ChartFrame.Series("班级平均分", ChartFrame.PALETTE[0], r.getCourseAverages())},
                "考试科目", "平均分数（满分100）", "当前统计学生总数：" + all.size() + " 人    班级总成绩平均值：" + Student.formatScore(r.getTotalAverage()));
    }

    private void updateEmbeddedHistogram() {
        List<Student> pool = studentService.search("", StudentService.SEARCH_ALL);
        int idx = histogramCourseBox.getSelectedIndex() - 1; // -1 表示平均分
        int[] bins = new int[10];
        for (Student s : pool) {
            double v = idx < 0 ? s.getAverageScore() : s.getScore(idx);
            int b = Math.max(0, Math.min(9, (int) (v / 10.0)));
            bins[b]++;
        }
        String[] cats = new String[10];
        double[] vals = new double[10];
        for (int i = 0; i < 10; i++) {
            cats[i] = i == 9 ? "90-100" : (i * 10) + "-" + (i * 10 + 9);
            vals[i] = bins[i];
        }
        String label = histogramCourseBox.getSelectedItem() + " 分布";
        embeddedChart.setChart(label + "直方图", cats,
                new ChartFrame.Series[]{new ChartFrame.Series("学生人数", ChartFrame.PALETTE[3], vals)},
                "分数段区间", "学生人数（人）", "样本总数：" + pool.size() + " 人（当数据服从以80为中心的正态分布时，70-89分段人数最多）");
    }

    // ==================== 4. 10 万正态分布测试 ====================

    private JPanel buildStressPanel() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setOpaque(false);
        p.setBorder(UiTheme.padding(14, 18, 16, 18));

        JPanel configCard = new JPanel(new BorderLayout(12, 12));
        configCard.setBackground(Color.WHITE);
        configCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER), UiTheme.padding(18, 20, 18, 20)));

        JLabel title = new JLabel("随机测试数据生成器（需求 8：10 万学生 · 学号唯一 · 各科以 80 为中心正态分布 · 导出文本文件）");
        title.setFont(UiTheme.font(Font.BOLD, 17));
        title.setForeground(UiTheme.PRIMARY_DARK);
        configCard.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(8, 6, 8, 12);
        countSpinner.setFont(UiTheme.font(Font.BOLD, 15));
        ((JSpinner.NumberEditor) countSpinner.getEditor()).getTextField().setColumns(12);
        form.add(new JLabel("生成学生数量："), gc);
        gc.gridx = 1;
        form.add(countSpinner, gc);
        gc.gridx = 2;
        gc.gridwidth = 3;
        JLabel hint = new JLabel("默认 100000 人，支持 100 ~ 1,000,000 人；成绩均值 80.0，标准差 8.0，范围限制在 [0, 100]。");
        hint.setFont(UiTheme.font(Font.PLAIN, 12));
        hint.setForeground(UiTheme.TEXT_MUTED);
        form.add(hint, gc);

        gc.gridy = 1;
        gc.gridx = 0;
        gc.gridwidth = 1;
        form.add(appendCheck, gc);
        gc.gridx = 1;
        gc.gridwidth = 4;
        form.add(exportTextCheck, gc);

        gc.gridy = 2;
        gc.gridx = 0;
        gc.gridwidth = 5;
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        startGenBtn = UiTheme.successButton("开始生成随机学生数据");
        startGenBtn.setFont(UiTheme.font(Font.BOLD, 15));
        JButton reportAfterBtn = UiTheme.primaryButton("查看学习情况报表");
        JButton backupBtn = UiTheme.lightButton("立即备份数据文件");
        JButton resetBtn = UiTheme.warningButton("恢复演示数据（48人）");
        buttons.add(startGenBtn);
        buttons.add(reportAfterBtn);
        buttons.add(backupBtn);
        buttons.add(resetBtn);
        form.add(buttons, gc);

        configCard.add(form, BorderLayout.CENTER);
        p.add(configCard, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setFont(UiTheme.font(Font.BOLD, 13));
        progressBar.setPreferredSize(new Dimension(0, 28));
        progressBar.setString("就绪 - 点击“开始生成随机学生数据”运行测试");
        center.add(progressBar, BorderLayout.NORTH);

        stressLog = new JTextArea();
        stressLog.setEditable(false);
        stressLog.setFont(UiTheme.font(Font.PLAIN, 14));
        stressLog.setMargin(new Insets(14, 16, 14, 16));
        stressLog.setText("【使用说明】\n"
                + "1. 默认覆盖当前列表并生成 10 万名随机学生（覆盖前会自动备份原数据文件，可随时恢复）。\n"
                + "2. 学号采用独立序列号游标递增，保证绝不重复、删除后也不复用。\n"
                + "3. 数学、Java、英语、体育四科成绩均采用 Box-Muller 变换采样正态分布（μ=80, σ=8），统计后输出实际均值和标准差。\n"
                + "4. 全部生成记录同步流式写入 output/ 目录下的文本文件，方便直接查看或作为测试样本。\n"
                + "5. 当前库中学生总数：" + studentDao.count() + " 人。\n");
        JScrollPane sp = new JScrollPane(stressLog);
        sp.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        center.add(sp, BorderLayout.CENTER);
        p.add(center, BorderLayout.CENTER);

        startGenBtn.addActionListener(e -> runBatchGeneration());
        reportAfterBtn.addActionListener(e -> {
            showCard(CARD_REPORT, "学习情况报表", subtitleForKey(CARD_REPORT));
            markActiveByText("学习情况报表");
        });
        backupBtn.addActionListener(e -> {
            try {
                String path = studentDao.backupDataFile();
                appendStressLog("数据文件已手动备份至：" + (path == null ? "（当前无数据可备份）" : path) + "\n");
                UiTheme.info(this, "备份完成！\n" + (path == null ? "当前无数据" : path));
            } catch (Exception ex) {
                UiTheme.error(this, "备份失败：" + ex.getMessage());
            }
        });
        resetBtn.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(this, "将自动备份当前数据并恢复为 48 名初始演示学生（含张子涵等），确定继续？",
                    "恢复演示数据", JOptionPane.YES_NO_OPTION);
            if (c == JOptionPane.YES_OPTION) {
                DemoDataGenerator.resetToDemoData(studentDao);
                appendStressLog("已恢复 48 名演示学生数据。\n");
                UiTheme.info(this, "已恢复 48 名演示学生！");
            }
        });

        return p;
    }

    private void markActiveByText(String text) {
        markActiveRecursive(getContentPane(), text);
    }

    private void markActiveRecursive(Container container, String text) {
        for (Component c : container.getComponents()) {
            if (c instanceof JButton && ((JButton) c).getText() != null
                    && ((JButton) c).getText().trim().equals(text)) {
                markActive((JButton) c);
            } else if (c instanceof Container && c != cards && !(c instanceof JScrollPane)) {
                markActiveRecursive((Container) c, text);
            }
        }
    }

    private void runBatchGeneration() {
        final int count = (Integer) countSpinner.getValue();
        final boolean append = appendCheck.isSelected();
        final boolean exportText = exportTextCheck.isSelected();

        if (!append && studentDao.count() > 1000) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "当前已有 " + studentDao.count() + " 名学生。生成 " + count + " 人数据前将自动备份原文件并替换现有列表，是否继续？",
                    "确认批量生成", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
        }

        startGenBtn.setEnabled(false);
        progressBar.setValue(0);
        progressBar.setString("正在准备生成...");
        stressLog.setText("[" + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "] 开始生成 " + count + " 名随机学生...\n");

        SwingWorker<StudentService.BatchGenerateResult, int[]> worker = new SwingWorker<StudentService.BatchGenerateResult, int[]>() {
            @Override
            protected StudentService.BatchGenerateResult doInBackground() {
                return studentService.generateRandomStudents(count, append, exportText, new StudentService.ProgressCallback() {
                    @Override
                    public void onProgress(int percent, int processed, int total) {
                        publish(new int[]{percent, processed, total});
                    }
                });
            }

            @Override
            protected void process(List<int[]> chunks) {
                if (chunks.isEmpty()) return;
                int[] last = chunks.get(chunks.size() - 1);
                progressBar.setValue(last[0]);
                progressBar.setString("生成中... " + last[0] + "%  （" + last[1] + " / " + last[2] + "）");
            }

            @Override
            protected void done() {
                startGenBtn.setEnabled(true);
                try {
                    StudentService.BatchGenerateResult r = get();
                    progressBar.setValue(100);
                    progressBar.setString("已完成！耗时 " + (r.elapsedMs / 1000.0) + " 秒");
                    StringBuilder sb = new StringBuilder(stressLog.getText());
                    sb.append("\n================ 生成结果报告 ================\n");
                    sb.append("生成成功人数：").append(r.count).append(" 人\n");
                    sb.append("总耗时：").append(r.elapsedMs).append(" ms（约 ").append(String.format(java.util.Locale.ROOT, "%.2f", r.elapsedMs / 1000.0)).append(" 秒）\n");
                    sb.append("学号范围：").append(r.firstId).append("  ~  ").append(r.lastId).append("（全部唯一、递增）\n");
                    sb.append(String.format(java.util.Locale.ROOT,
                            "各科实际均值：数学 %.2f，Java %.2f，英语 %.2f，体育 %.2f（理论值 80.00）\n",
                            r.means[0], r.means[1], r.means[2], r.means[3]));
                    sb.append(String.format(java.util.Locale.ROOT,
                            "各科标准差：  数学 %.2f，Java %.2f，英语 %.2f，体育 %.2f（理论值 8.00）\n",
                            r.stdDevs[0], r.stdDevs[1], r.stdDevs[2], r.stdDevs[3]));
                    if (r.textFilePath != null) sb.append("文本文件已导出：").append(r.textFilePath).append("\n");
                    if (r.backupPath != null) sb.append("原数据备份文件：").append(r.backupPath).append("\n");
                    sb.append("当前数据库学生总数：").append(studentDao.count()).append(" 人\n");
                    stressLog.setText(sb.toString());

                    int choice = JOptionPane.showConfirmDialog(MainFrame.this,
                            "成功生成 " + r.count + " 名随机学生！耗时 " + (r.elapsedMs / 1000.0) + " 秒。\n是否立即打开“学习情况报表”查看班级统计？\n（注：10万人排序与统计约需 1~2 秒）",
                            "批量生成完成", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
                    if (choice == JOptionPane.YES_OPTION) {
                        showCard(CARD_REPORT, "学习情况报表", subtitleForKey(CARD_REPORT));
                        markActiveByText("学习情况报表");
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    progressBar.setString("生成失败：" + cause.getMessage());
                    appendStressLog("\n[错误] " + cause.getMessage() + "\n");
                    UiTheme.error(MainFrame.this, "生成失败：" + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void appendStressLog(String s) {
        stressLog.append(s);
        stressLog.setCaretPosition(stressLog.getDocument().getLength());
    }

    // ==================== 学生端面板 ====================

    private final JLabel selfInfoLabel = new JLabel();
    private DefaultTableModel selfTableModel;

    private JPanel buildStudentSelfPanel() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setOpaque(false);
        p.setBorder(UiTheme.padding(18, 24, 20, 24));

        JPanel top = new JPanel(new BorderLayout(12, 12));
        top.setBackground(Color.WHITE);
        top.setBorder(UiTheme.padding(20, 24, 20, 24));
        selfInfoLabel.setFont(UiTheme.font(Font.BOLD, 16));
        selfInfoLabel.setForeground(UiTheme.NAVY);
        top.add(selfInfoLabel, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        JButton chartBtn = UiTheme.primaryButton("我的各科成绩柱状图");
        JButton exportBtn = UiTheme.successButton("导出我的成绩单 Excel");
        JButton reportBtn = UiTheme.lightButton("查看成绩对比表");
        btns.add(chartBtn);
        btns.add(exportBtn);
        btns.add(reportBtn);
        top.add(btns, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);

        selfTableModel = new DefaultTableModel(new String[]{"科目", "我的成绩", "班级平均值", "与班级均值差值", "班级排名参考"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable t = new JTable(selfTableModel);
        t.setFont(UiTheme.font(Font.PLAIN, 15));
        t.setRowHeight(40);
        t.getTableHeader().setFont(UiTheme.font(Font.BOLD, 14));
        t.getTableHeader().setBackground(new Color(30, 64, 175));
        t.getTableHeader().setForeground(Color.WHITE);
        DefaultTableCellRenderer cr = new DefaultTableCellRenderer();
        cr.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < 5; i++) t.getColumnModel().getColumn(i).setCellRenderer(cr);

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(UiTheme.padding(12, 12, 12, 12));
        card.add(new JScrollPane(t), BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);

        chartBtn.addActionListener(e -> {
            Student me = studentService.findById(currentUser.getStudentId());
            if (me != null) ChartFrame.showSingleStudent(studentService, me);
        });
        exportBtn.addActionListener(e -> {
            Student me = studentService.findById(currentUser.getStudentId());
            if (me != null) {
                List<Student> one = new ArrayList<>();
                one.add(me);
                ExportHelper.exportStudents(this, one, "个人成绩单_" + me.getName());
            }
        });
        reportBtn.addActionListener(e -> new ReportFrame(studentService, currentUser).setVisible(true));

        return p;
    }

    private void refreshStudentSelfPanel() {
        if (selfTableModel == null) return;
        Student me = studentService.findById(currentUser.getStudentId());
        selfTableModel.setRowCount(0);
        if (me == null) {
            selfInfoLabel.setText("未找到学号 " + currentUser.getStudentId() + " 对应的学生记录。");
            return;
        }
        List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
        ScoreReport cr = studentService.getReportService().buildReport(all, 0);
        int rank = studentService.getReportService().rankOf(all, me.getId());
        selfInfoLabel.setText("<html>" + me.getName() + " 同学　|　学号：" + me.getId() + "　|　班级：" + me.getClassName()
                + "<br><br>个人总分：" + Student.formatScore(me.getTotalScore()) + "　个人平均分：" + Student.formatScore(me.getAverageScore())
                + "　班级排名：第 " + rank + " 名 / 共 " + all.size() + " 人</html>");

        String[] names = {"数学", "Java", "英语", "体育"};
        for (int i = 0; i < 4; i++) {
            double v = me.getScore(i);
            double avg = cr.getCourseAverage(i);
            double d = v - avg;
            selfTableModel.addRow(new String[]{names[i], Student.formatScore(v), Student.formatScore(avg),
                    (d >= 0 ? "+" : "") + Student.formatScore(d), "高于班级均值" + (d >= 0 ? "（表现优秀）" : "（继续努力）")});
        }
        selfTableModel.addRow(new String[]{"总成绩 / 平均分", Student.formatScore(me.getTotalScore()) + " / " + Student.formatScore(me.getAverageScore()),
                Student.formatScore(cr.getTotalAverage()) + " / " + Student.formatScore(cr.getOverallAverage()), "—", "全班共 " + all.size() + " 人参与统计"});
    }

    private void refreshStudentChart() {
        if (embeddedChart == null) return;
        Student me = studentService.findById(currentUser.getStudentId());
        if (me == null) return;
        List<Student> all = studentService.search("", StudentService.SEARCH_ALL);
        ScoreReport cr = studentService.getReportService().buildReport(all, 0);
        embeddedChart.setChart(me.getName() + " 各科成绩与班级平均分对比", ChartFrame.COURSE_NAMES,
                new ChartFrame.Series[]{
                        new ChartFrame.Series("我的成绩", ChartFrame.PALETTE[0], new double[]{me.getMathScore(), me.getJavaScore(), me.getEnglishScore(), me.getSportScore()}),
                        new ChartFrame.Series("班级平均成绩", ChartFrame.PALETTE[1], cr.getCourseAverages())},
                "考试科目", "分数（满分100）",
                "个人平均分 " + Student.formatScore(me.getAverageScore()) + " 分　班级平均 " + Student.formatScore(cr.getOverallAverage()) + " 分");
    }

    // ==================== 修改密码 ====================

    private void showChangePasswordDialog() {
        JDialog d = new JDialog(this, "修改登录密码", Dialog.ModalityType.APPLICATION_MODAL);
        d.setSize(420, 290);
        d.setLocationRelativeTo(this);
        JPanel root = new JPanel(new GridBagLayout());
        root.setBorder(UiTheme.padding(20, 24, 20, 24));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 6, 8, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        JPasswordField oldP = new JPasswordField(16);
        JPasswordField newP = new JPasswordField(16);
        JPasswordField cfmP = new JPasswordField(16);
        JLabel[] labels = {new JLabel("原密码："), new JLabel("新密码（6~32位）："), new JLabel("确认新密码：")};
        Component[] fields = {oldP, newP, cfmP};
        for (int i = 0; i < 3; i++) {
            gc.gridx = 0;
            gc.gridy = i;
            root.add(labels[i], gc);
            gc.gridx = 1;
            root.add(fields[i], gc);
        }
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = UiTheme.primaryButton("确认修改");
        JButton cancel = UiTheme.lightButton("取消");
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> {
            try {
                authService.changePassword(currentUser, new String(oldP.getPassword()),
                        new String(newP.getPassword()), new String(cfmP.getPassword()));
                d.dispose();
                UiTheme.info(this, "密码修改成功！下次请使用新密码登录。");
            } catch (Exception ex) {
                UiTheme.warn(d, ex.getMessage());
            }
        });
        btns.add(cancel);
        btns.add(ok);
        gc.gridx = 0;
        gc.gridy = 3;
        gc.gridwidth = 2;
        root.add(btns, gc);
        d.getRootPane().setDefaultButton(ok);
        d.setContentPane(root);
        d.setVisible(true);
    }

    /** 供自动化截图脚本切换至指定标签页（正常手工操作不调用）。 */
    public void debugSwitchTab(String key) {
        String title = titleOfKey(key);
        showCard(key, title, subtitleForKey(key));
        markActiveByText(title);
        if (CARD_STUDENTS.equals(key)) {
            markActiveByText("学生信息管理");
        }
    }

    private String titleOfKey(String key) {
        if (CARD_REPORT.equals(key)) return "学习情况报表";
        if (CARD_CHART.equals(key)) return "成绩图表分析";
        if (CARD_STRESS.equals(key)) return "10万正态测试";
        if (CARD_MY.equals(key)) return "我的成绩总览";
        if (CARD_MY_CHART.equals(key)) return "我的成绩柱状图";
        return "学生信息管理";
    }

    /** 供截图工具预览 10 万随机数据的测试摘要文本（不覆盖当前数据库）。 */
    public String previewStressStatsText() {
        NumberFormat nf = NumberFormat.getInstance();
        return "10 万学生随机生成演示 | 当前库 " + nf.format(studentDao.count()) + " 人";
    }
}
