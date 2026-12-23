package com.zhangzihan.sms.service;

import com.zhangzihan.sms.model.ScoreReport;
import com.zhangzihan.sms.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 学习情况报表统计服务。
 *
 * @author 张子涵
 */
public class ReportService {
    public static final String[] SORT_MODES = {
            "按总成绩平均值降序（默认）",
            "按总成绩降序",
            "按数学成绩降序",
            "按Java成绩降序",
            "按英语成绩降序",
            "按体育成绩降序"
    };

    public ScoreReport buildReport(List<Student> students, int sortModeIndex) {
        List<Student> sorted = new ArrayList<Student>(students);
        sortInPlace(sorted, sortModeIndex);

        double[] sums = new double[Student.COURSES.length];
        double totalSum = 0;
        double avgSum = 0;
        for (Student s : sorted) {
            for (int i = 0; i < Student.COURSES.length; i++) {
                sums[i] += s.getScore(i);
            }
            totalSum += s.getTotalScore();
            avgSum += s.getAverageScore();
        }
        double[] averages = new double[sums.length];
        int n = sorted.size();
        double totalAvg = 0;
        if (n > 0) {
            for (int i = 0; i < sums.length; i++) {
                averages[i] = Student.round2(sums[i] / n);
                totalAvg += averages[i];
            }
            totalAvg = Student.round2(totalAvg);
        }
        double overallAvg = n > 0 ? Student.round2(totalAvg / Student.COURSES.length) : 0.0;
        return new ScoreReport(sorted, averages, totalAvg, overallAvg);
    }

    public void sortInPlace(List<Student> list, int sortModeIndex) {
        Comparator<Student> comparator;
        switch (sortModeIndex) {
            case 1: comparator = scoreComparator(s -> s.getTotalScore()); break;
            case 2: comparator = scoreComparator(s -> s.getMathScore()); break;
            case 3: comparator = scoreComparator(s -> s.getJavaScore()); break;
            case 4: comparator = scoreComparator(s -> s.getEnglishScore()); break;
            case 5: comparator = scoreComparator(s -> s.getSportScore()); break;
            case 0:
            default:
                comparator = scoreComparator(s -> s.getAverageScore());
                break;
        }
        Collections.sort(list, comparator);
    }

    /** 按指标降序，分数相同时再按总成绩降序、学号升序，保证排名稳定唯一 */
    private static Comparator<Student> scoreComparator(final ScoreKey key) {
        return new Comparator<Student>() {
            @Override
            public int compare(Student a, Student b) {
                int c = Double.compare(key.value(b), key.value(a));
                if (c != 0) return c;
                c = Double.compare(b.getTotalScore(), a.getTotalScore());
                if (c != 0) return c;
                return a.getId().compareTo(b.getId());
            }
        };
    }

    @FunctionalInterface
    private interface ScoreKey {
        double value(Student s);
    }

    /** 计算某学生在当前全班列表中的名次（按平均分降序） */
    public int rankOf(List<Student> allStudents, String studentId) {
        List<Student> sorted = new ArrayList<Student>(allStudents);
        sortInPlace(sorted, 0);
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).getId().equals(studentId)) {
                return i + 1;
            }
        }
        return -1;
    }
}
