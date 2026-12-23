package com.zhangzihan.sms.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 学习情况报表数据模型：包含排序后的学生列表、各科班级平均值及班级总成绩平均值。
 *
 * @author 张子涵
 */
public class ScoreReport {
    private final List<Student> rankedStudents; // 已按个人平均分（或指定规则）降序排列
    private final double[] courseAverages;      // 各科班级平均值
    private final double totalAverage;          // 班级总成绩平均值（各班均之和）
    private final double overallAverage;        // 全班个人平均分再平均

    public ScoreReport(List<Student> rankedStudents, double[] courseAverages,
                       double totalAverage, double overallAverage) {
        this.rankedStudents = Collections.unmodifiableList(new ArrayList<Student>(rankedStudents));
        this.courseAverages = courseAverages.clone();
        this.totalAverage = totalAverage;
        this.overallAverage = overallAverage;
    }

    public List<Student> getRankedStudents() {
        return rankedStudents;
    }

    public double[] getCourseAverages() {
        return courseAverages.clone();
    }

    public double getCourseAverage(int index) {
        return courseAverages[index];
    }

    /** 班级总成绩平均值 */
    public double getTotalAverage() {
        return totalAverage;
    }

    public double getOverallAverage() {
        return overallAverage;
    }

    public int getStudentCount() {
        return rankedStudents.size();
    }

    /** 表头：与文章要求一一对应 */
    public static String[] headers() {
        return new String[]{"排名", "学号", "姓名", "数学", "Java", "英语", "体育", "总成绩", "个人平均分"};
    }

    /** 将报表转换为表格行（首行为“班级平均值”汇总行，其余为降序学生成绩行） */
    public List<String[]> toTableRows(boolean includeSummaryRow) {
        List<String[]> rows = new ArrayList<String[]>();
        if (includeSummaryRow) {
            rows.add(new String[]{
                    "-", "-", "班级平均值（" + rankedStudents.size() + "人）",
                    Student.formatScore(courseAverages[0]),
                    Student.formatScore(courseAverages[1]),
                    Student.formatScore(courseAverages[2]),
                    Student.formatScore(courseAverages[3]),
                    Student.formatScore(totalAverage),
                    Student.formatScore(overallAverage)
            });
        }
        for (int i = 0; i < rankedStudents.size(); i++) {
            Student s = rankedStudents.get(i);
            rows.add(new String[]{
                    String.valueOf(i + 1), s.getId(), s.getName(),
                    Student.formatScore(s.getMathScore()),
                    Student.formatScore(s.getJavaScore()),
                    Student.formatScore(s.getEnglishScore()),
                    Student.formatScore(s.getSportScore()),
                    Student.formatScore(s.getTotalScore()),
                    Student.formatScore(s.getAverageScore())
            });
        }
        return rows;
    }
}
