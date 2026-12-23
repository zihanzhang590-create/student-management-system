package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.service.StudentService;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * 分课程成绩录入 / 修改对话框：支持按学号定位单个学生、为多人设置同一科成绩或仅勾选修改某几科。
 *
 * @author 张子涵
 */
public class ScoreEditDialog extends JDialog {
    private final StudentService service;
    private final JTextField locateField = new JTextField(14);
    private final JLabel studentInfoLabel = new JLabel("尚未选择学生");
    private final JCheckBox[] checks = new JCheckBox[4];
    private final JTextField[] fields = new JTextField[4];
    private String targetId;

    public ScoreEditDialog(Window owner, StudentService service, List<String> initialIds) {
        super(owner, "分课程成绩录入 / 修改", ModalityType.APPLICATION_MODAL);
        this.service = service;
        setSize(520, 450);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(UiTheme.padding(20, 24, 20, 24));
        root.setBackground(Color.WHITE);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(new JLabel("输入学号定位："));
        top.add(locateField);
        JButton locateBtn = UiTheme.lightButton("查询并加载");
        top.add(locateBtn);
        root.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);
        studentInfoLabel.setFont(UiTheme.font(Font.BOLD, 15));
        studentInfoLabel.setForeground(UiTheme.PRIMARY_DARK);
        studentInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(studentInfoLabel);
        center.add(Box.createVerticalStrut(12));

        JLabel hint = new JLabel("勾选需要修改的科目（不勾选则保持原成绩不变）：");
        hint.setFont(UiTheme.font(Font.PLAIN, 13));
        hint.setForeground(UiTheme.TEXT_MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(hint);
        center.add(Box.createVerticalStrut(10));

        String[] names = {"数学", "Java", "英语", "体育"};
        JPanel grid = new JPanel(new GridLayout(4, 3, 12, 12));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        for (int i = 0; i < 4; i++) {
            checks[i] = new JCheckBox(names[i], true);
            checks[i].setOpaque(false);
            fields[i] = new JTextField("85.00", 10);
            final int idx = i;
            fields[i].getDocument().addDocumentListener(new SimpleDocListener() {
                @Override
                protected void update() {
                    checks[idx].setSelected(true);
                }
            });
            checks[i].addActionListener(e -> fields[idx].setEnabled(checks[idx].isSelected()));
            grid.add(checks[i]);
            grid.add(fields[i]);
            JLabel unit = new JLabel("分（0~100，保留两位小数）");
            unit.setForeground(UiTheme.TEXT_MUTED);
            grid.add(unit);
        }
        center.add(grid);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton cancel = UiTheme.lightButton("取消");
        JButton save = UiTheme.primaryButton("保存成绩");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> {
            try {
                if (targetId == null && initialIds != null && !initialIds.isEmpty()) targetId = initialIds.get(0);
                if (targetId == null) {
                    Student st = requireFromInput();
                    targetId = st.getId();
                }
                Double[] vals = new Double[4];
                for (int i = 0; i < 4; i++) {
                    if (checks[i].isSelected()) {
                        vals[i] = Double.parseDouble(fields[i].getText().trim());
                        StudentService.validateScore(vals[i]);
                    }
                }
                if (initialIds != null && initialIds.size() > 1) {
                    int n = 0;
                    for (String id : initialIds) {
                        try {
                            service.updateCourseScores(id, vals[0], vals[1], vals[2], vals[3]);
                            n++;
                        } catch (Exception ignored) {
                        }
                    }
                    UiTheme.info(owner, "已批量更新 " + n + " 名学生的所选科目成绩！");
                } else {
                    service.updateCourseScores(targetId, vals[0], vals[1], vals[2], vals[3]);
                    UiTheme.info(owner, "学生 " + targetId + " 的成绩已保存！");
                }
                dispose();
            } catch (NumberFormatException ex) {
                UiTheme.warn(this, "成绩请输入有效数字（0~100）。");
            } catch (Exception ex) {
                UiTheme.warn(this, ex.getMessage());
            }
        });
        buttons.add(cancel);
        buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);

        locateBtn.addActionListener(e -> loadByInput());
        locateField.addActionListener(e -> loadByInput());
        if (initialIds != null && !initialIds.isEmpty()) {
            targetId = initialIds.get(0);
            showStudent(service.findById(targetId), initialIds.size());
        }
        setContentPane(root);
    }

    private void loadByInput() {
        try {
            Student st = requireFromInput();
            targetId = st.getId();
            showStudent(st, 1);
        } catch (Exception ex) {
            UiTheme.warn(this, ex.getMessage());
        }
    }

    private Student requireFromInput() {
        String id = locateField.getText().trim();
        if (id.isEmpty()) throw new IllegalArgumentException("请输入要查询成绩的学号。");
        Student st = service.findById(id);
        if (st == null) throw new IllegalArgumentException("未找到学号为 " + id + " 的学生，请核对学号后再试！");
        return st;
    }

    private void showStudent(Student st, int batchSize) {
        if (st == null) {
            studentInfoLabel.setText("未找到该学号对应的学生");
            return;
        }
        locateField.setText(st.getId());
        studentInfoLabel.setText(batchSize > 1
                ? "批量录入：" + batchSize + " 名学生（当前预览：" + st.getName() + " " + st.getId() + "）"
                : "当前学生：" + st.getName() + " | 学号 " + st.getId() + " | " + st.getClassName());
        double[] vals = {st.getMathScore(), st.getJavaScore(), st.getEnglishScore(), st.getSportScore()};
        for (int i = 0; i < 4; i++) fields[i].setText(Student.formatScore(vals[i]));
    }

    private abstract static class SimpleDocListener implements javax.swing.event.DocumentListener {
        protected abstract void update();

        @Override
        public void insertUpdate(javax.swing.event.DocumentEvent e) {
            update();
        }

        @Override
        public void removeUpdate(javax.swing.event.DocumentEvent e) {
            update();
        }

        @Override
        public void changedUpdate(javax.swing.event.DocumentEvent e) {
            update();
        }
    }
}
