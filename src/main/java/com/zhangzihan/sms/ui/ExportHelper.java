package com.zhangzihan.sms.ui;

import com.zhangzihan.sms.model.ScoreReport;
import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.util.CsvExporter;
import com.zhangzihan.sms.util.ExcelExporter;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * Excel（流式 xlsx）与 CSV 导出工具。
 *
 * @author 张子涵
 */
public final class ExportHelper {
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    public static final String[] STUDENT_HEADERS = {"序号", "学号", "姓名", "性别", "出生日期", "班级",
            "数学", "Java", "英语", "体育", "总成绩", "个人平均分"};

    private ExportHelper() {
    }

    public static Path outputDir() {
        String configured = System.getProperty("app.output.dir", "output");
        return Paths.get(configured).toAbsolutePath().normalize();
    }

    public static void exportReport(Window parent, ScoreReport report, String filePrefix) {
        if (report == null) {
            warn(parent, "当前没有可导出的报表数据。");
            return;
        }
        try {
            Path dir = Files.createDirectories(outputDir());
            String base = filePrefix + "_" + LocalDateTime.now().format(TS);
            Path xlsx = dir.resolve(base + ".xlsx");
            Path csv = dir.resolve(base + ".csv");

            final List<String[]> rows = report.toTableRows(true);
            List<ExcelExporter.SheetSpec> sheets = new ArrayList<>();
            sheets.add(new ExcelExporter.SheetSpec("学习情况报表",
                    Arrays.asList(ScoreReport.headers()),
                    new int[]{8, 16, 14, 10, 10, 10, 10, 12, 14},
                    new HashSet<>(Arrays.asList(0, 3, 4, 5, 6, 7, 8)),
                    sink -> {
                        for (String[] r : rows) sink.row(r[2].startsWith("班级"), r);
                    }));
            List<Student> list = report.getRankedStudents();
            final String[] distHeaders = {"分数段", "数学", "Java", "英语", "体育"};
            final int[][] dist = computeDistribution(list);
            sheets.add(new ExcelExporter.SheetSpec("分数段统计",
                    Arrays.asList(distHeaders), new int[]{14, 12, 12, 12, 12},
                    new HashSet<>(Arrays.asList(1, 2, 3, 4)), sink -> {
                        String[] labels = {"90-100（优秀）", "80-89", "70-79", "60-69", "0-59（不及格）"};
                        for (int i = 0; i < labels.length; i++) {
                            sink.row(false, labels[i],
                                    String.valueOf(dist[i][0]), String.valueOf(dist[i][1]),
                                    String.valueOf(dist[i][2]), String.valueOf(dist[i][3]));
                        }
                    }));

            ExcelExporter.writeWorkbook(xlsx, sheets);
            CsvExporter.write(csv, Arrays.asList(ScoreReport.headers()),
                    sink -> {
                        for (String[] r : rows) sink.row(false, r);
                    });

            int choice = JOptionPane.showConfirmDialog(parent,
                    "<html>导出成功！共导出 " + report.getStudentCount() + " 名学生的成绩报表。<br>"
                            + "Excel 文件：" + xlsx.getFileName() + "（双工作表，xlsx）<br>"
                            + "CSV 文件：" + csv.getFileName() + "（带 BOM，可直接用 Excel 打开）<br><br>是否立即打开所在文件夹？</html>",
                    "导出成功", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) openFolder(dir);
        } catch (Exception ex) {
            error(parent, "导出失败：" + ex.getMessage());
        }
    }

    public static void exportStudents(Window parent, List<Student> students, String filePrefix) {
        if (students == null || students.isEmpty()) {
            warn(parent, "当前列表为空，没有可导出的学生记录。");
            return;
        }
        try {
            Path dir = Files.createDirectories(outputDir());
            Path xlsx = dir.resolve(filePrefix + "_" + LocalDateTime.now().format(TS) + ".xlsx");
            List<String[]> rows = new ArrayList<>();
            int idx = 1;
            for (Student s : students) {
                rows.add(new String[]{String.valueOf(idx++), s.getId(), s.getName(), s.getGender(),
                        s.getBirthDate(), s.getClassName(),
                        Student.formatScore(s.getMathScore()), Student.formatScore(s.getJavaScore()),
                        Student.formatScore(s.getEnglishScore()), Student.formatScore(s.getSportScore()),
                        Student.formatScore(s.getTotalScore()), Student.formatScore(s.getAverageScore())});
            }
            List<ExcelExporter.SheetSpec> sheets = new ArrayList<>();
            sheets.add(new ExcelExporter.SheetSpec("学生成绩表", Arrays.asList(STUDENT_HEADERS),
                    new int[]{8, 16, 14, 8, 14, 14, 10, 10, 10, 10, 12, 12},
                    new HashSet<>(Arrays.asList(0, 6, 7, 8, 9, 10, 11)),
                    sink -> {
                        for (String[] r : rows) sink.row(false, r);
                    }));
            ExcelExporter.writeWorkbook(xlsx, sheets);
            int choice = JOptionPane.showConfirmDialog(parent,
                    "成功导出 " + students.size() + " 条记录到：\n" + xlsx.toAbsolutePath() + "\n\n是否打开所在文件夹？",
                    "导出成功", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) openFolder(dir);
        } catch (Exception ex) {
            error(parent, "导出失败：" + ex.getMessage());
        }
    }

    private static int[][] computeDistribution(List<Student> list) {
        int[][] dist = new int[5][4];
        for (Student s : list) {
            for (int c = 0; c < 4; c++) {
                double v = s.getScore(c);
                int bucket;
                if (v >= 90) bucket = 0;
                else if (v >= 80) bucket = 1;
                else if (v >= 70) bucket = 2;
                else if (v >= 60) bucket = 3;
                else bucket = 4;
                dist[bucket][c]++;
            }
        }
        return dist;
    }

    public static void openFolder(Path dir) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile());
            } else {
                Runtime.getRuntime().exec(new String[]{"explorer.exe", dir.toAbsolutePath().toString()});
            }
        } catch (Exception ex) {
            try {
                Runtime.getRuntime().exec(new String[]{"explorer.exe", dir.toAbsolutePath().toString()});
            } catch (IOException ignored) {
            }
        }
    }

    public static void warn(Window parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "提示", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Window parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "操作成功", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Window parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "操作提示", JOptionPane.ERROR_MESSAGE);
    }
}
