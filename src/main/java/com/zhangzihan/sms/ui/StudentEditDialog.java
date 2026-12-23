package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.service.StudentService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

/**
 * 新增 / 修改学生基本信息及四科成绩对话框（学号只读不可修改）。
 *
 * @author 张子涵
 */
public class StudentEditDialog extends JDialog {
    private final JTextField idField = new JTextField();
    private final JTextField nameField = new JTextField();
    private final JComboBox<String> genderBox = new JComboBox<>(new String[]{"男", "女"});
    private final JTextField birthField = new JTextField();
    private final JComboBox<String> classBox = new JComboBox<>(
            new String[]{"计算机2401", "软件2402", "网络2403", "大数据2404", "人工智能2401"});
    private final JTextField[] scoreFields = new JTextField[4];

    public StudentEditDialog(Window owner, final StudentService studentService, final Student existing) {
        super(owner, existing == null ? "添加学生" : "修改学生信息 - " + existing.getId(), ModalityType.APPLICATION_MODAL);
        boolean edit = existing != null;
        setSize(480, 500);
        setLocationRelativeTo(owner);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(UiTheme.padding(20, 26, 20, 26));
        root.setBackground(Color.WHITE);

        JLabel title = new JLabel(edit ? "修改学生信息（学号锁定不可修改）" : "添加学生（学号自动生成唯一编号）");
        title.setFont(UiTheme.font(Font.BOLD, 18));
        title.setForeground(UiTheme.PRIMARY_DARK);
        root.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(8, 4, 8, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        idField.setText(edit ? existing.getId() : studentService.peekNextStudentId() + "（预览）");
        idField.setEditable(false);
        idField.setBackground(new Color(241, 245, 249));

        nameField.setText(edit ? existing.getName() : "");
        genderBox.setSelectedItem(edit ? existing.getGender() : "男");
        birthField.setText(edit ? existing.getBirthDate() : LocalDate.now().minusYears(18).withMonth(5).withDayOfMonth(20).toString());
        classBox.setEditable(true);
        classBox.setSelectedItem(edit ? existing.getClassName() : "计算机2401");

        String[] labels = {"学号", "姓名 *", "性别", "出生日期", "班级", "数学 (0~100)", "Java (0~100)", "英语 (0~100)", "体育 (0~100)"};
        Component[] comps = new Component[9];
        comps[0] = idField;
        comps[1] = nameField;
        comps[2] = genderBox;
        comps[3] = birthField;
        comps[4] = classBox;
        double[] vals = edit ? new double[]{existing.getMathScore(), existing.getJavaScore(), existing.getEnglishScore(), existing.getSportScore()}
                : new double[]{85.00, 90.00, 88.50, 80.00};
        for (int i = 0; i < 4; i++) {
            scoreFields[i] = new JTextField(String.format(java.util.Locale.ROOT, "%.2f", vals[i]));
            comps[5 + i] = scoreFields[i];
        }

        for (int i = 0; i < labels.length; i++) {
            gc.gridx = 0;
            gc.gridy = i;
            gc.weightx = 0;
            JLabel l = new JLabel(labels[i]);
            l.setFont(UiTheme.font(Font.BOLD, 13));
            grid.add(l, gc);
            gc.gridx = 1;
            gc.weightx = 1;
            comps[i].setFont(UiTheme.font(Font.PLAIN, 14));
            grid.add(comps[i], gc);
        }
        root.add(grid, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel tip = new JLabel("提示：出生日期格式 yyyy-MM-dd；姓名模糊查询支持同名多人。");
        tip.setFont(UiTheme.font(Font.PLAIN, 11));
        tip.setForeground(UiTheme.TEXT_MUTED);
        bottom.add(tip, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        buttons.setOpaque(false);
        JButton cancel = UiTheme.lightButton("取消");
        JButton ok = UiTheme.primaryButton(edit ? "保存修改" : "确认添加");
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                String gender = (String) genderBox.getSelectedItem();
                String birth = birthField.getText().trim();
                String clazz = String.valueOf(classBox.getSelectedItem()).trim();
                double[] scores = parseScores();
                if (edit) {
                    studentService.updateStudent(existing.getId(), name, gender, birth, clazz,
                            scores[0], scores[1], scores[2], scores[3]);
                    UiTheme.info(owner, "学生 " + name + "（学号 " + existing.getId() + "）信息已更新，学号保持不变。");
                } else {
                    Student saved = studentService.addStudent(name, gender, birth, clazz,
                            scores[0], scores[1], scores[2], scores[3]);
                    UiTheme.info(owner, "添加成功！自动生成唯一学号：" + saved.getId());
                }
                dispose();
            } catch (Exception ex) {
                UiTheme.warn(this, ex.getMessage());
            }
        });
        buttons.add(cancel);
        buttons.add(ok);
        bottom.add(buttons, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(ok);
        setContentPane(root);
    }

    private double[] parseScores() {
        double[] r = new double[4];
        String[] names = {"数学", "Java", "英语", "体育"};
        for (int i = 0; i < 4; i++) {
            try {
                r[i] = Double.parseDouble(scoreFields[i].getText().trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(names[i] + "成绩请输入有效数字（0~100）");
            }
            StudentService.validateScore(r[i]);
        }
        return r;
    }
}
