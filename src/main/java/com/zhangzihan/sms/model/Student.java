package com.zhangzihan.sms.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 学生实体类。
 * 学号由系统自动生成且唯一，一经创建不可修改（不提供学号 setter）。
 * 科目设置：数学、Java、英语、体育（参考原文“数学、Java与体育四门课”描述，补全为四门课程）。
 *
 * @author 张子涵
 */
public class Student {
    public static final String[] COURSES = {"数学", "Java", "英语", "体育"};

    private final String id;
    private String name;
    private String gender;
    private String birthDate; // ISO-8601：yyyy-MM-dd
    private String className;
    private double mathScore;
    private double javaScore;
    private double englishScore;
    private double sportScore;

    public Student(String id, String name, String gender, String birthDate, String className,
                   double mathScore, double javaScore, double englishScore, double sportScore) {
        this.id = id;
        this.name = name;
        this.gender = gender;
        this.birthDate = birthDate;
        this.className = className;
        this.mathScore = round2(mathScore);
        this.javaScore = round2(javaScore);
        this.englishScore = round2(englishScore);
        this.sportScore = round2(sportScore);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(String birthDate) {
        this.birthDate = birthDate;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public double getMathScore() {
        return mathScore;
    }

    public void setMathScore(double mathScore) {
        this.mathScore = round2(mathScore);
    }

    public double getJavaScore() {
        return javaScore;
    }

    public void setJavaScore(double javaScore) {
        this.javaScore = round2(javaScore);
    }

    public double getEnglishScore() {
        return englishScore;
    }

    public void setEnglishScore(double englishScore) {
        this.englishScore = round2(englishScore);
    }

    public double getSportScore() {
        return sportScore;
    }

    public void setSportScore(double sportScore) {
        this.sportScore = round2(sportScore);
    }

    public double getScore(int courseIndex) {
        switch (courseIndex) {
            case 0: return mathScore;
            case 1: return javaScore;
            case 2: return englishScore;
            default: return sportScore;
        }
    }

    public void setScore(int courseIndex, double value) {
        switch (courseIndex) {
            case 0: this.mathScore = round2(value); break;
            case 1: this.javaScore = round2(value); break;
            case 2: this.englishScore = round2(value); break;
            case 3: this.sportScore = round2(value); break;
            default: throw new IllegalArgumentException("课程索引超出范围：" + courseIndex);
        }
    }

    /** 总成绩（四门课程之和，保留两位小数） */
    public double getTotalScore() {
        return round2(mathScore + javaScore + englishScore + sportScore);
    }

    /** 个人平均分（总成绩 / 4，保留两位小数） */
    public double getAverageScore() {
        return round2(getTotalScore() / COURSES.length);
    }

    /** 生成新的学生对象副本，用于修改信息时保证原学号不变 */
    public Student copyWithInfo(String newName, String newGender, String newBirthDate, String newClassName) {
        return new Student(id, newName, newGender, newBirthDate, newClassName,
                mathScore, javaScore, englishScore, sportScore);
    }

    /** 序列化为单行制表符分隔文本（带转义），供本地文件持久化使用 */
    public String toDataRow() {
        StringBuilder sb = new StringBuilder(128);
        appendField(sb, id);
        appendField(sb, name);
        appendField(sb, gender);
        appendField(sb, birthDate);
        appendField(sb, className);
        appendField(sb, formatScore(mathScore));
        appendField(sb, formatScore(javaScore));
        appendField(sb, formatScore(englishScore));
        appendField(sb, formatScore(sportScore));
        return sb.toString();
    }

    public static Student fromDataRow(String line) {
        String[] parts = splitEscaped(line, 9);
        if (parts.length != 9) {
            throw new IllegalArgumentException("数据行字段数量不正确（期望9列，实际" + parts.length + "列）");
        }
        return new Student(
                parts[0], parts[1], parts[2], parts[3], parts[4],
                Double.parseDouble(parts[5]), Double.parseDouble(parts[6]),
                Double.parseDouble(parts[7]), Double.parseDouble(parts[8])
        );
    }

    private static void appendField(StringBuilder sb, String value) {
        if (sb.length() > 0) {
            sb.append('\t');
        }
        sb.append(escape(value == null ? "" : value));
    }

    public static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '\t': sb.append("\\t"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        boolean escaping = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!escaping) {
                if (c == '\\') {
                    escaping = true;
                } else {
                    sb.append(c);
                }
            } else {
                switch (c) {
                    case 't': sb.append('\t'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    default: sb.append(c);
                }
                escaping = false;
            }
        }
        if (escaping) {
            sb.append('\\');
        }
        return sb.toString();
    }

    public static String[] splitEscaped(String line, int expectedMin) {
        java.util.List<String> fields = new java.util.ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        boolean escaping = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escaping) {
                switch (c) {
                    case 't': cur.append('\t'); break;
                    case 'n': cur.append('\n'); break;
                    case 'r': cur.append('\r'); break;
                    default: cur.append(c);
                }
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else if (c == '\t') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (escaping) {
            cur.append('\\');
        }
        fields.add(cur.toString());
        return fields.toArray(new String[0]);
    }

    public static double round2(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("分数必须是有限数值");
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static String formatScore(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student)) return false;
        Student other = (Student) o;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Student{id='" + id + "', name='" + name + "', avg=" + formatScore(getAverageScore()) + "}";
    }
}
