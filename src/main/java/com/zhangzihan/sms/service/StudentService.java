package com.zhangzihan.sms.service;

import com.zhangzihan.sms.dao.FileStudentDao;
import com.zhangzihan.sms.dao.StudentDao;
import com.zhangzihan.sms.model.Student;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 学生业务逻辑服务：参数校验、增删改查、模糊检索、排序分页、10万正态分布测试数据生成。
 *
 * @author 张子涵
 */
public class StudentService {
    public static final String SEARCH_ALL = "全部（学号或姓名）";
    public static final String SEARCH_BY_ID = "按学号精确查询";
    public static final String SEARCH_BY_NAME = "按姓名模糊查询";

    public static final String[] SORT_OPTIONS = {
            "按学号升序（默认）", "按平均分降序", "按总成绩降序",
            "按数学降序", "按Java降序", "按英语降序", "按体育降序"
    };

    private static final DateTimeFormatter STRICT_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final String[] SURNAMES = {
            "张", "王", "李", "赵", "刘", "陈", "杨", "黄", "周", "吴", "徐", "孙", "胡", "朱", "高",
            "林", "何", "郭", "马", "罗", "梁", "宋", "郑", "谢", "韩", "唐", "冯", "于", "董", "萧",
            "程", "曹", "袁", "邓", "许", "傅", "沈", "曾", "彭", "吕", "苏", "卢", "蒋", "蔡", "贾"
    };
    private static final char[] GIVEN_CHARS = (
            "伟芳娜敏静丽强磊军洋勇艳杰娟涛明超秀霞平刚桂英华玉萍红鹏斌宇浩凯秀兰旭鹏轩浩然子涵梓萱一诺"
            + "俊杰思远晨曦雨桐欣怡可欣若曦语嫣宇航泽洋瑞霖思源嘉怡晨曦博文雅琪天佑沐阳若溪知夏听澜").toCharArray();
    private static final String[] CLASS_NAMES = {"计算机2401", "软件2402", "网络2403", "大数据2404", "人工智能2401"};

    private final StudentDao studentDao;
    private final ReportService reportService = new ReportService();

    public StudentService(StudentDao studentDao) {
        this.studentDao = studentDao;
    }

    public String peekNextStudentId() {
        return studentDao.peekNextStudentId();
    }

    public Student addStudent(String name, String gender, String birthDate, String className,
                              double math, double javaScore, double english, double sport) {
        String cleanName = validateInfo(name, gender, birthDate, className);
        validateScore(math);
        validateScore(javaScore);
        validateScore(english);
        validateScore(sport);
        String id = FileStudentDao.formatId(studentDao.reserveSequence(1));
        Student stu = new Student(id, cleanName, gender, birthDate.trim(), className.trim(),
                math, javaScore, english, sport);
        if (!studentDao.writeStudent(stu)) {
            throw new IllegalStateException("学号冲突，请重试：" + id);
        }
        return stu;
    }

    public Student updateStudent(String id, String name, String gender, String birthDate, String className,
                                 double math, double javaScore, double english, double sport) {
        Student existing = requireStudent(id);
        String cleanName = validateInfo(name, gender, birthDate, className);
        validateScore(math);
        validateScore(javaScore);
        validateScore(english);
        validateScore(sport);
        // 学号取数据库中原记录的不可变 id，外部传入任何新学号都不会生效
        Student updated = new Student(existing.getId(), cleanName, gender, birthDate.trim(), className.trim(),
                math, javaScore, english, sport);
        if (!studentDao.update(updated)) {
            throw new IllegalStateException("修改失败：该学生不存在");
        }
        return updated;
    }

    /** 分课程录入成绩：传 null 表示该科保持原成绩不变 */
    public Student updateCourseScores(String id, Double math, Double javaScore, Double english, Double sport) {
        Student existing = requireStudent(id);
        Double[] updates = {math, javaScore, english, sport};
        for (Double v : updates) {
            if (v != null) {
                validateScore(v);
            }
        }
        Student updated = copy(existing);
        if (math != null) updated.setMathScore(math);
        if (javaScore != null) updated.setJavaScore(javaScore);
        if (english != null) updated.setEnglishScore(english);
        if (sport != null) updated.setSportScore(sport);
        studentDao.update(updated);
        return updated;
    }

    public boolean deleteStudent(String id) {
        requireStudent(id);
        return studentDao.delete(id);
    }

    public boolean deleteStudents(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        return studentDao.deleteAll(ids);
    }

    public Student findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        return studentDao.findStudentById(id.trim());
    }

    public Student requireStudent(String id) {
        Student s = findById(id);
        if (s == null) {
            throw new IllegalArgumentException("学号 " + id + " 不存在，请核对后重试");
        }
        return s;
    }

    public List<Student> findByNameFuzzy(String name) {
        if (name == null || name.trim().isEmpty()) {
            return new ArrayList<Student>();
        }
        return studentDao.findStudentByName(name.trim());
    }

    /** 综合查询入口：按学号精确、按姓名模糊或混合搜索 */
    public List<Student> search(String keyword, String mode) {
        String key = keyword == null ? "" : keyword.trim();
        List<Student> base;
        if (key.isEmpty() || SEARCH_ALL.equals(mode)) {
            base = studentDao.displayAllStudent();
            if (!key.isEmpty()) {
                List<Student> filtered = new ArrayList<Student>();
                for (Student s : base) {
                    if (s.getId().equals(key) || s.getName().toLowerCase(java.util.Locale.CHINA)
                            .contains(key.toLowerCase(java.util.Locale.CHINA))) {
                        filtered.add(s);
                    }
                }
                base = filtered;
            }
        } else if (SEARCH_BY_ID.equals(mode)) {
            base = new ArrayList<Student>();
            Student exact = studentDao.findStudentById(key);
            if (exact != null) {
                base.add(exact);
            }
        } else {
            base = studentDao.findStudentByName(key);
        }
        sortStudents(base, 0);
        return base;
    }

    public void sortStudents(List<Student> list, int sortOptionIndex) {
        switch (sortOptionIndex) {
            case 1: Collections.sort(list, comparatorBy(new ValueOf() { public double get(Student s) { return s.getAverageScore(); } })); break;
            case 2: Collections.sort(list, comparatorBy(new ValueOf() { public double get(Student s) { return s.getTotalScore(); } })); break;
            case 3: Collections.sort(list, comparatorBy(new ValueOf() { public double get(Student s) { return s.getMathScore(); } })); break;
            case 4: Collections.sort(list, comparatorBy(new ValueOf() { public double get(Student s) { return s.getJavaScore(); } })); break;
            case 5: Collections.sort(list, comparatorBy(new ValueOf() { public double get(Student s) { return s.getEnglishScore(); } })); break;
            case 6: Collections.sort(list, comparatorBy(new ValueOf() { public double get(Student s) { return s.getSportScore(); } })); break;
            default: Collections.sort(list, new Comparator<Student>() {
                @Override public int compare(Student a, Student b) { return a.getId().compareTo(b.getId()); }
            });
        }
    }

    private interface ValueOf {
        double get(Student s);
    }

    private static Comparator<Student> comparatorBy(final ValueOf v) {
        return new Comparator<Student>() {
            @Override public int compare(Student a, Student b) {
                int c = Double.compare(v.get(b), v.get(a));
                return c != 0 ? c : a.getId().compareTo(b.getId());
            }
        };
    }

    /** 分页切片，pageIndex 从 1 开始 */
    public List<Student> page(List<Student> source, int pageIndex, int pageSize) {
        if (pageSize <= 0) pageSize = 50;
        int totalPages = Math.max(1, (source.size() + pageSize - 1) / pageSize);
        int p = Math.max(1, Math.min(pageIndex, totalPages));
        int from = Math.min(source.size(), (p - 1) * pageSize);
        int to = Math.min(source.size(), from + pageSize);
        return new ArrayList<Student>(source.subList(from, to));
    }

    public int totalPages(int totalItems, int pageSize) {
        if (pageSize <= 0) pageSize = 50;
        return Math.max(1, (totalItems + pageSize - 1) / pageSize);
    }

    /** 班级统计指标（仪表盘卡片使用） */
    public ClassStats computeStats(List<Student> students) {
        int n = students.size();
        double[] sums = new double[4];
        double avgSum = 0;
        int passCount = 0;
        for (Student s : students) {
            for (int i = 0; i < 4; i++) sums[i] += s.getScore(i);
            avgSum += s.getAverageScore();
            if (s.getAverageScore() >= 60.0) passCount++;
        }
        double[] avgs = new double[4];
        for (int i = 0; i < 4; i++) avgs[i] = n == 0 ? 0 : Student.round2(sums[i] / n);
        double meanAvg = n == 0 ? 0 : Student.round2(avgSum / n);
        double passRate = n == 0 ? 0 : Student.round2(passCount * 100.0 / n);
        return new ClassStats(n, meanAvg, passRate, avgs);
    }

    public ReportService getReportService() {
        return reportService;
    }

    /**
     * 随机生成测试学生：学号唯一递增，各科成绩以 80 为中心服从正态分布（Box-Muller 变换，
     * 标准差 8，拒绝采样约束在 [0,100]），并将结果写入文本文件供测试。
     */
    public BatchGenerateResult generateRandomStudents(int count, boolean append, boolean exportText,
                                                      ProgressCallback callback) {
        if (count <= 0 || count > 2000000) {
            throw new IllegalArgumentException("生成数量须在 1~2000000 之间");
        }
        long startTime = System.nanoTime();
        String backupPath = null;
        if (!append) {
            if (studentDao.count() > 0) {
                backupPath = studentDao.backupDataFile();
            }
        }

        Random random = ThreadLocalRandom.current();
        double mean = 80.0;
        double stdDev = 8.0;
        double[] sums = new double[4];
        double[] sumSquares = new double[4];
        String firstId = null;
        String lastId = null;

        int chunkSize = 5000;
        int processed = 0;
        String textFilePath = null;
        Path textTmp = null;
        BufferedWriter textWriter = null;
        if (exportText) {
            Path outDir = resolveOutputDir();
            String stamp = java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
            final Path outFile = outDir.resolve("随机学生测试数据_" + count + "人_" + stamp + ".txt");
            textTmp = outDir.resolve(outFile.getFileName().toString() + ".tmp");
            textFilePath = outFile.toAbsolutePath().toString();
            try {
                textWriter = Files.newBufferedWriter(textTmp, StandardCharsets.UTF_8);
                textWriter.write("# 随机生成学生测试数据（Box-Muller 正态分布，目标均值=" + mean + "，标准差=" + stdDev + "，生成人数=" + count + "）");
                textWriter.newLine();
                textWriter.write("学号\t姓名\t性别\t出生日期\t班级\t数学\tJava\t英语\t体育\t总成绩\t平均分");
                textWriter.newLine();
            } catch (IOException e) {
                throw new IllegalStateException("创建测试文本文件失败", e);
            }
        }

        studentDao.beginBatch();
        try {
            if (!append) {
                studentDao.clearAll();
            }
            long startSeq = studentDao.reserveSequence(count);
            List<Student> chunk = new ArrayList<Student>(chunkSize);
            for (int i = 0; i < count; i++) {
                String id = FileStudentDao.formatId(startSeq + i);
                if (firstId == null) firstId = id;
                lastId = id;
                String name = randomChineseName(random);
                String gender = random.nextBoolean() ? "男" : "女";
                String birth = randomBirthDate(random);
                String cls = CLASS_NAMES[random.nextInt(CLASS_NAMES.length)];

                double[] scores = new double[4];
                for (int c = 0; c < 4; c++) {
                    double v = normalClamped(random, mean, stdDev);
                    scores[c] = v;
                    sums[c] += v;
                    sumSquares[c] += v * v;
                }
                Student s = new Student(id, name, gender, birth, cls, scores[0], scores[1], scores[2], scores[3]);
                chunk.add(s);
                if (textWriter != null) {
                    try {
                        textWriter.write(s.getId() + "\t" + s.getName() + "\t" + s.getGender() + "\t" + s.getBirthDate()
                                + "\t" + s.getClassName() + "\t" + Student.formatScore(s.getMathScore()) + "\t"
                                + Student.formatScore(s.getJavaScore()) + "\t" + Student.formatScore(s.getEnglishScore())
                                + "\t" + Student.formatScore(s.getSportScore()) + "\t"
                                + Student.formatScore(s.getTotalScore()) + "\t" + Student.formatScore(s.getAverageScore()));
                        textWriter.newLine();
                    } catch (java.io.IOException ioEx) {
                        throw new IllegalStateException("写入测试导出文本失败", ioEx);
                    }
                }
                processed++;
                if (chunk.size() >= chunkSize || i == count - 1) {
                    studentDao.writeStudents(chunk);
                    chunk.clear();
                    if (callback != null) {
                        callback.onProgress((int) (processed * 100L / count), processed, count);
                    }
                }
            }
        } finally {
            studentDao.endBatch();
            if (textWriter != null) {
                try {
                    textWriter.close();
                    Files.move(textTmp, java.nio.file.Paths.get(textFilePath),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    throw new IllegalStateException("完成测试文本文件写入失败", e);
                }
            }
        }
        long elapsedMs = (System.nanoTime() - startTime) / 1_000_000L;

        double[] means = new double[4];
        double[] stds = new double[4];
        for (int c = 0; c < 4; c++) {
            means[c] = Student.round2(sums[c] / count);
            double variance = Math.max(0, sumSquares[c] / count - (sums[c] / count) * (sums[c] / count));
            stds[c] = Student.round2(Math.sqrt(variance));
        }
        if (callback != null) {
            callback.onProgress(100, count, count);
        }
        return new BatchGenerateResult(count, elapsedMs, firstId, lastId, textFilePath, backupPath, means, stds);
    }

    private static Path resolveOutputDir() {
        String custom = System.getProperty("app.output.dir");
        Path dir = custom != null ? java.nio.file.Paths.get(custom) : java.nio.file.Paths.get("output");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    private static double normalClamped(Random random, double mean, double stdDev) {
        for (int attempt = 0; attempt < 1000; attempt++) {
            double u1 = random.nextDouble();
            while (u1 <= 1e-12) u1 = random.nextDouble();
            double u2 = random.nextDouble();
            double z = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
            double v = mean + stdDev * z;
            if (v >= 0.0 && v <= 100.0) {
                return Student.round2(v);
            }
        }
        return mean;
    }

    private static String randomChineseName(Random random) {
        String surname = SURNAMES[random.nextInt(SURNAMES.length)];
        char c1 = GIVEN_CHARS[random.nextInt(GIVEN_CHARS.length)];
        if (random.nextInt(5) == 0) {
            return surname + c1; // 约 20% 单字名，20% 概率重名更明显
        }
        char c2 = GIVEN_CHARS[random.nextInt(GIVEN_CHARS.length)];
        return surname + c1 + c2;
    }

    private static String randomBirthDate(Random random) {
        LocalDate start = LocalDate.of(2004, 1, 1);
        int maxDays = 6 * 365; // 2004~2009
        return start.plusDays(random.nextInt(maxDays)).format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private static String validateInfo(String name, String gender, String birthDate, String className) {
        if (name == null || name.trim().isEmpty() || name.trim().length() > 20) {
            throw new IllegalArgumentException("姓名不能为空且长度不超过 20 个字符");
        }
        if (!"男".equals(gender) && !"女".equals(gender)) {
            throw new IllegalArgumentException("性别只能选择“男”或“女”");
        }
        String bd = birthDate == null ? "" : birthDate.trim();
        try {
            LocalDate date = LocalDate.parse(bd, STRICT_DATE);
            if (!date.format(DateTimeFormatter.ISO_LOCAL_DATE).equals(bd)) {
                throw new IllegalArgumentException("日期格式须为 yyyy-MM-dd，例如 2006-09-01");
            }
            if (date.isAfter(LocalDate.now()) || date.getYear() < 1950) {
                throw new IllegalArgumentException("出生日期须在 1950-01-01 至今天之间");
            }
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("出生日期无效（格式 yyyy-MM-dd，且须为真实日期，如不能为2月30日）");
        }
        if (className == null || className.trim().isEmpty() || className.trim().length() > 30) {
            throw new IllegalArgumentException("班级不能为空且长度不超过 30 个字符");
        }
        return name.trim();
    }

    public static void validateScore(double score) {
        if (!Double.isFinite(score) || score < 0.0 || score > 100.0) {
            throw new IllegalArgumentException("成绩必须在 0 ~ 100 分之间（当前输入：" + score + "）");
        }
    }

    private static Student copy(Student s) {
        return new Student(s.getId(), s.getName(), s.getGender(), s.getBirthDate(), s.getClassName(),
                s.getMathScore(), s.getJavaScore(), s.getEnglishScore(), s.getSportScore());
    }

    @FunctionalInterface
    public interface ProgressCallback {
        void onProgress(int percent, int processed, int total);
    }

    public static final class ClassStats {
        public final int totalStudents;
        public final double meanAverage;
        public final double passRatePercent;
        public final double[] courseAverages;

        ClassStats(int totalStudents, double meanAverage, double passRatePercent, double[] courseAverages) {
            this.totalStudents = totalStudents;
            this.meanAverage = meanAverage;
            this.passRatePercent = passRatePercent;
            this.courseAverages = courseAverages;
        }
    }

    public static final class BatchGenerateResult {
        public final int count;
        public final long elapsedMs;
        public final String firstId;
        public final String lastId;
        public final String textFilePath;
        public final String backupPath;
        public final double[] means;
        public final double[] stdDevs;

        BatchGenerateResult(int count, long elapsedMs, String firstId, String lastId,
                            String textFilePath, String backupPath, double[] means, double[] stdDevs) {
            this.count = count;
            this.elapsedMs = elapsedMs;
            this.firstId = firstId;
            this.lastId = lastId;
            this.textFilePath = textFilePath;
            this.backupPath = backupPath;
            this.means = means;
            this.stdDevs = stdDevs;
        }
    }
}
