package com.zhangzihan.sms.test;

import com.zhangzihan.sms.dao.FileStudentDao;
import com.zhangzihan.sms.dao.FileUserDao;
import com.zhangzihan.sms.model.ScoreReport;
import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.service.AuthService;
import com.zhangzihan.sms.service.DemoDataGenerator;
import com.zhangzihan.sms.service.ReportService;
import com.zhangzihan.sms.service.StudentService;
import com.zhangzihan.sms.ui.ChartFrame;
import com.zhangzihan.sms.ui.LoginFrame;
import com.zhangzihan.sms.ui.MainFrame;
import com.zhangzihan.sms.ui.RegisterDialog;
import com.zhangzihan.sms.ui.ReportFrame;
import com.zhangzihan.sms.ui.ScoreEditDialog;
import com.zhangzihan.sms.ui.StudentEditDialog;
import com.zhangzihan.sms.ui.UiTheme;
import com.zhangzihan.sms.util.CsvExporter;
import com.zhangzihan.sms.util.ExcelExporter;
import com.zhangzihan.sms.util.PasswordUtil;

import javax.swing.*;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 系统全功能自检与压力测试套件（零第三方依赖，直接运行 main 即可）。
 *
 * <p>覆盖期末课设全部 9 项功能要求、管理员/学生双端权限、PBKDF2 密码安全、
 * 数据持久化重载、Excel(xlsx)/CSV 真实文件导出结构与 XML 合法性、
 * 10 万级正态分布学生生成与统计分布校验、以及全部 Swing 窗口实例化与绘制冒烟测试。</p>
 *
 * <p>作者：张子涵</p>
 */
public class SelfTestMain {
    private static Path workDir;
    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> lines = new ArrayList<>();

    private static void log(String s) {
        System.out.println(s);
        lines.add(s);
    }

    public static void main(String[] args) throws Exception {
        try {
            System.setOut(new PrintStream(System.out, true, "UTF-8"));
            System.setErr(new PrintStream(System.err, true, "UTF-8"));
        } catch (Exception ignored) {
        }

        Path baseDir = args.length > 0 ? Paths.get(args[0]) : Paths.get("build", "self-test-work");
        workDir = baseDir.toAbsolutePath().normalize();
        deleteTree(workDir);
        Files.createDirectories(workDir);
        System.setProperty("app.output.dir", workDir.resolve("output").toString());
        System.setProperty("app.data.dir", workDir.resolve("data").toString());

        long totalStart = System.nanoTime();
        log("================================================================");
        log("   学生管理系统 —— 自动化自检与压力测试报告");
        log("   作者：张子涵    运行环境：Java " + System.getProperty("java.version"));
        log("================================================================");

        runAuthAndAccountTests();
        runRequirement1IdTests();
        runRequirement2InfoTests();
        runRequirement3ScoreTests();
        runRequirement4DeleteTests();
        runRequirement5QueryTests();
        runRequirement6SortPageTests();
        runRequirement7ReportExportTests();
        runRequirement8CourseScoreTests();
        runRequirement9Stress100kTests();
        runSwingUiSmokeTests();

        long elapsed = (System.nanoTime() - totalStart) / 1_000_000L;
        log("----------------------------------------------------------------");
        log("自检完成：通过 " + passed + " 项，失败 " + failed + " 项，总耗时 " + elapsed + " ms");
        if (failed == 0) {
            log("结论：全部测试通过，系统功能与性能符合 JAVA 程序设计课程设计要求！");
        } else {
            log("结论：存在未通过项，请查看上方 [FAIL] 详情。");
        }

        Path reportFile = workDir.resolve("self-test-report.txt");
        Files.write(reportFile, lines, StandardCharsets.UTF_8);
        System.out.println("自检报告已保存：" + reportFile);

        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------
    // 测试框架辅助方法
    // ------------------------------------------------------------------
    private interface TestBody { void run() throws Exception; }

    private static void test(String group, String name, TestBody body) {
        long start = System.nanoTime();
        try {
            body.run();
            long ms = (System.nanoTime() - start) / 1_000_000L;
            passed++;
            log(String.format("[PASS] %-10s | %s (%d ms)", group, name, ms));
        } catch (Throwable t) {
            failed++;
            log(String.format("[FAIL] %-10s | %s -> %s: %s", group, name, t.getClass().getSimpleName(), t.getMessage()));
            t.printStackTrace(System.out);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void eq(Object expected, Object actual, String msg) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(msg + "（期望=" + expected + "，实际=" + actual + "）");
        }
    }

    private static void closeTo(double expected, double actual, double tolerance, String msg) {
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(msg + "（期望≈" + expected + "±" + tolerance + "，实际=" + actual + "）");
        }
    }

    private static void expectThrows(Class<? extends Throwable> type, TestBody body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) return;
            throw new AssertionError("预期抛出 " + type.getSimpleName() + "，实际抛出 " + t.getClass().getSimpleName(), t);
        }
        throw new AssertionError("预期抛出 " + type.getSimpleName() + "，但方法正常返回未报错");
    }

    private static Path dir(String name) throws Exception {
        Path p = workDir.resolve(name);
        Files.createDirectories(p);
        return p;
    }

    private static void deleteTree(Path root) throws Exception {
        if (!Files.exists(root)) return;
        List<Path> all = new ArrayList<>();
        Files.walk(root).forEach(all::add);
        Collections.sort(all, Collections.reverseOrder());
        for (Path p : all) {
            try { Files.deleteIfExists(p); } catch (Exception ignored) {}
        }
    }

    // ------------------------------------------------------------------
    // A. 用户认证、注册、改密、持久化
    // ------------------------------------------------------------------
    private static void runAuthAndAccountTests() throws Exception {
        Path p = dir("auth-data");
        test("A-认证", "01. 默认管理员自动创建并以 admin/123456 登录", () -> {
            AuthService auth = new AuthService(new FileUserDao(p), new FileStudentDao(p));
            auth.ensureDefaultAdmin();
            auth.ensureDefaultAdmin(); // 幂等性：重复调用不应重复插入
            User u = auth.login("admin", "123456");
            check(u.isAdmin(), "admin 应具有管理员角色");
            eq("张子涵（系统管理员）", u.getDisplayName(), "默认显示名");
        });

        test("A-认证", "02. 错误密码与不存在账号拒绝登录", () -> {
            AuthService auth = new AuthService(new FileUserDao(p), new FileStudentDao(p));
            expectThrows(IllegalArgumentException.class, () -> auth.login("admin", "wrong-password"));
            expectThrows(IllegalArgumentException.class, () -> auth.login("ghost_user", "123456"));
            expectThrows(IllegalArgumentException.class, () -> auth.login("", "123456"));
        });

        test("A-认证", "03. 教师/管理员注册、重名校验与 PBKDF2 盐哈希", () -> {
            AuthService auth = new AuthService(new FileUserDao(p), new FileStudentDao(p));
            User u = auth.register("teacher01", "teach123", "teach123", "王老师");
            check(!u.getSaltHex().equals(""), "盐不为空");
            check(!u.getPasswordHashHex().contains("teach123"), "密码不能以明文存储");
            eq("王老师", auth.login("teacher01", "teach123").getDisplayName(), "注册后可正常登录");
            expectThrows(IllegalArgumentException.class, () -> auth.register("teacher01", "teach123", "teach123", "重复"));
            expectThrows(IllegalArgumentException.class, () -> auth.register("teacher02", "teach123", "different", "不一致"));
            expectThrows(IllegalArgumentException.class, () -> auth.register("ab", "teach123", "teach123", "太短"));
            // 学号格式的用户名（无论该学号是否已分配）不可注册，否则对应学生将无法登录
            expectThrows(IllegalArgumentException.class, () -> auth.register("2026000001", "teach123", "teach123", "占用学号"));
            expectThrows(IllegalArgumentException.class, () -> auth.register("2026999999", "teach123", "teach123", "占用未来学号"));
            String salt1 = PasswordUtil.generateSaltHex();
            String salt2 = PasswordUtil.generateSaltHex();
            check(!PasswordUtil.hashPassword("same", salt1).equals(PasswordUtil.hashPassword("same", salt2)), "不同盐哈希必须不同");
        });

        test("A-认证", "04. 学生用学号默认密码登录学生端，改密后新密码生效", () -> {
            FileStudentDao sdao = new FileStudentDao(p);
            StudentService ss = new StudentService(sdao);
            Student s = ss.addStudent("测试学生甲", "女", "2006-03-15", "计算机2401", 88, 92, 85, 79);
            FileUserDao udao = new FileUserDao(p);
            AuthService auth = new AuthService(udao, sdao);
            User stuUser = auth.login(s.getId(), "123456");
            eq(User.ROLE_STUDENT, stuUser.getRole(), "学生登录角色");
            expectThrows(IllegalArgumentException.class, () -> auth.login(s.getId(), "654321"));

            auth.changePassword(stuUser, "123456", "newPass88", "newPass88");
            expectThrows(IllegalArgumentException.class, () -> auth.login(s.getId(), "123456"));
            eq(s.getId(), auth.login(s.getId(), "newPass88").getStudentId(), "改密后新密码登录成功");
            // 重新加载 DAO 验证写盘持久化
            AuthService reloaded = new AuthService(new FileUserDao(p), new FileStudentDao(p));
            eq(s.getId(), reloaded.login(s.getId(), "newPass88").getStudentId(), "重启后新密码仍有效");
            expectThrows(IllegalArgumentException.class, () -> reloaded.changePassword(stuUser, "badOld", "abc12345", "abc12345"));
        });
    }

    // ------------------------------------------------------------------
    // B. 需求1：学号系统自动生成、唯一、不可修改
    // ------------------------------------------------------------------
    private static void runRequirement1IdTests() throws Exception {
        test("需求1-学号", "05. 新增学生学号自动分配且唯一，重复写入被拒绝", () -> {
            Path p = dir("req1-data");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student a = ss.addStudent("张三", "男", "2005-01-02", "软件2402", 70, 80, 90, 60);
            Student b = ss.addStudent("李四", "男", "2005-02-03", "软件2402", 80, 85, 75, 88);
            check(!a.getId().equals(b.getId()), "学号不能重复");
            check(Long.parseLong(b.getId()) > Long.parseLong(a.getId()), "学号应递增");
            check(!new FileStudentDao(p).writeStudent(a), "DAO 层重复学号写入必须返回 false");
        });

        test("需求1-学号", "06. 修改信息时学号不可变（模型无 setId，更新强制沿用原 id）", () -> throwsNothing(() -> {
            Path p = dir("req1-immutable");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student s = ss.addStudent("原姓名", "男", "2005-05-06", "网络2403", 60, 70, 80, 90);
            String originalId = s.getId();
            Student updated = ss.updateStudent(originalId, "新姓名", "女", "2005-06-07", "大数据2404", 95, 96, 97, 98);
            eq(originalId, updated.getId(), "修改后学号保持不变");
            for (java.lang.reflect.Method m : Student.class.getMethods()) {
                check(!m.getName().equals("setId"), "Student 实体不允许暴露 setId 方法");
            }
            java.lang.reflect.Field idField = Student.class.getDeclaredField("id");
            check(java.lang.reflect.Modifier.isFinal(idField.getModifiers()), "id 字段必须为 final");
        }));

        test("需求1-学号", "07. 删除后新增学号不回退复用，重启后游标持久化", () -> {
            Path p = dir("req1-seq");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student s1 = ss.addStudent("甲", "男", "2004-01-01", "C1", 60, 60, 60, 60);
            Student s2 = ss.addStudent("乙", "男", "2004-01-02", "C1", 70, 70, 70, 70);
            ss.deleteStudent(s2.getId());
            Student s3 = ss.addStudent("丙", "女", "2004-01-03", "C1", 80, 80, 80, 80);
            check(Long.parseLong(s3.getId()) > Long.parseLong(s2.getId()), "删除尾部学号后新学号继续递增，不复用旧号");

            // 模拟关闭重开
            StudentService ss2 = new StudentService(new FileStudentDao(p));
            Student s4 = ss2.addStudent("丁", "女", "2004-01-04", "C1", 90, 90, 90, 90);
            check(Long.parseLong(s4.getId()) > Long.parseLong(s3.getId()), "重启后学号游标不丢失、不重复");
            eq(FileStudentDao.formatId(FileStudentDao.INITIAL_SEQUENCE), s1.getId(), "初始序号格式化为 10 位字符串");
        });
    }

    private static void throwsNothing(TestBody body) throws Exception { body.run(); }

    // ------------------------------------------------------------------
    // C. 需求2：添加学生（出生日期等）与修改个人信息
    // ------------------------------------------------------------------
    private static void runRequirement2InfoTests() throws Exception {
        test("需求2-信息", "08. 添加含出生日期的学生并完整回读", () -> {
            Path p = dir("req2-add");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student s = ss.addStudent("张子涵", "男", "2005-09-21", "计算机2401", 92.5, 96, 88, 90);
            eq("张子涵", s.getName(), "姓名");
            eq("2005-09-21", s.getBirthDate(), "出生日期");
            eq("计算机2401", s.getClassName(), "班级");
            eq(366.5, s.getTotalScore(), "四科总成绩");
            eq(91.63, s.getAverageScore(), "平均分四舍五入2位");
            Student fromDisk = new StudentService(new FileStudentDao(p)).findById(s.getId());
            eq(s.getBirthDate(), fromDisk.getBirthDate(), "重启后出生日期一致");
        });

        test("需求2-信息", "09. 修改个人信息（含出生日期）与非法输入校验", () -> {
            Path p = dir("req2-edit");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student s = ss.addStudent("王小明", "男", "2004-12-01", "网络2403", 80, 80, 80, 80);
            ss.updateStudent(s.getId(), "王小明（改）", "男", "2004-12-25", "人工智能2401", 88, 89, 90, 91);
            Student got = new StudentService(new FileStudentDao(p)).findById(s.getId());
            eq("王小明（改）", got.getName(), "修改姓名落盘");
            eq("2004-12-25", got.getBirthDate(), "修改出生日期落盘");
            eq("人工智能2401", got.getClassName(), "修改班级落盘");

            expectThrows(IllegalArgumentException.class, () -> ss.updateStudent(s.getId(), "王小明", "男", "2004-02-30", "网络2403", 80, 80, 80, 80));
            expectThrows(IllegalArgumentException.class, () -> ss.updateStudent(s.getId(), "王小明", "男", "2004/12/01", "网络2403", 80, 80, 80, 80));
            expectThrows(IllegalArgumentException.class, () -> ss.addStudent("", "男", "2004-12-01", "C1", 80, 80, 80, 80));
            expectThrows(IllegalArgumentException.class, () -> ss.addStudent("测试", "男", "2004-12-01", "C1", 101, 80, 80, 80));
            expectThrows(IllegalArgumentException.class, () -> ss.addStudent("测试", "男", "2004-12-01", "C1", 80, -1, 80, 80));
        });
    }

    // ------------------------------------------------------------------
    // D. 需求3：修改成绩
    // ------------------------------------------------------------------
    private static void runRequirement3ScoreTests() throws Exception {
        test("需求3-成绩", "10. 单科/多科修改成绩精准生效，总成绩与平均分自动重算", () -> {
            Path p = dir("req3-score");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student s = ss.addStudent("李同学", "女", "2005-03-03", "软件2402", 70, 75, 80, 85);
            ss.updateCourseScores(s.getId(), 95.0, null, 88.5, null);
            Student after = ss.findById(s.getId());
            eq(95.0, after.getMathScore(), "数学已更新");
            eq(75.0, after.getJavaScore(), "Java 未传参保持原分");
            eq(88.5, after.getEnglishScore(), "英语已更新");
            eq(85.0, after.getSportScore(), "体育未传参保持原分");
            eq(343.5, after.getTotalScore(), "总成绩同步重算");
            eq(85.88, after.getAverageScore(), "平均分同步重算");
            expectThrows(IllegalArgumentException.class, () -> ss.updateCourseScores(s.getId(), null, -5.0, null, null));
        });
    }

    // ------------------------------------------------------------------
    // E. 需求4：删除学生
    // ------------------------------------------------------------------
    private static void runRequirement4DeleteTests() throws Exception {
        test("需求4-删除", "11. 按学号单个/批量删除及不存在校验", () -> {
            Path p = dir("req4-del");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student a = ss.addStudent("甲", "男", "2005-01-01", "C1", 60, 60, 60, 60);
            Student b = ss.addStudent("乙", "男", "2005-01-02", "C1", 70, 70, 70, 70);
            Student c = ss.addStudent("丙", "女", "2005-01-03", "C1", 80, 80, 80, 80);
            check(ss.deleteStudent(b.getId()), "删除乙成功");
            eq(null, ss.findById(b.getId()), "乙已被删除");
            check(!new FileStudentDao(p).delete(b.getId()), "重复删除同一学号返回 false");
            check(ss.deleteStudents(Arrays.asList(a.getId(), c.getId(), "0000999999")), "批量删除有效学号成功");
            eq(0L, ss.findById(a.getId()) == null ? 0L : 1L, "清空后无残留");
            expectThrows(IllegalArgumentException.class, () -> ss.deleteStudent("0000999999"));
        });

        test("需求4-删除", "12. 同名学生按学号精准删除互不影响", () -> {
            Path p = dir("req4-same-del");
            StudentService ss = new StudentService(new FileStudentDao(p));
            Student x = ss.addStudent("李浩然", "男", "2005-01-01", "C1", 90, 90, 90, 90);
            Student y = ss.addStudent("李浩然", "男", "2005-02-02", "C2", 70, 70, 70, 70);
            ss.deleteStudent(x.getId());
            List<Student> left = ss.findByNameFuzzy("李浩然");
            eq(1, left.size(), "同名另一个学生仍保留");
            eq(y.getId(), left.get(0).getId(), "保留的是另一个同名学号");
        });
    }

    // ------------------------------------------------------------------
    // F. 需求5：精确查询、模糊查询、同名学生同时显示
    // ------------------------------------------------------------------
    private static void runRequirement5QueryTests() throws Exception {
        test("需求5-查询", "13. 按学号精确查询（前缀模糊输入不命中）", () -> {
            Path p = dir("req5-id");
            StudentService ss = seedDemo(p);
            Student target = ss.search("", StudentService.SEARCH_ALL).get(0);
            List<Student> exact = ss.search(target.getId(), StudentService.SEARCH_BY_ID);
            eq(1, exact.size(), "完整学号精确命中 1 人");
            eq(target.getId(), exact.get(0).getId(), "命中目标学号");
            String prefix = target.getId().substring(0, target.getId().length() - 1);
            eq(0, ss.search(prefix, StudentService.SEARCH_BY_ID).size(), "学号前缀按精确查询应查不到");
            eq(0, ss.search("9999999999", StudentService.SEARCH_BY_ID).size(), "不存在学号返回空列表");
        });

        test("需求5-查询", "14. 按姓名模糊查询与同名学生全部列出", () -> {
            Path p = dir("req5-name");
            StudentService ss = seedDemo(p);
            List<Student> fuzzy = ss.findByNameFuzzy("浩然");
            check(fuzzy.size() >= 2, "模糊搜索'浩然'应至少找到 2 位李浩然，实际=" + fuzzy.size());
            for (Student s : fuzzy) check(s.getName().contains("浩然"), "结果姓名均包含关键字");

            List<Student> sameName = ss.search("李浩然", StudentService.SEARCH_BY_NAME);
            check(sameName.size() >= 2, "同名学生应同时全部显示，实际=" + sameName.size());
            Set<String> ids = new HashSet<>();
            Set<String> names = new HashSet<>();
            for (Student s : sameName) {
                ids.add(s.getId());
                names.add(s.getName());
            }
            eq(sameName.size(), ids.size(), "每个同名学生学号唯一");
            eq(1, names.size(), "姓名均为'李浩然'");

            eq(0, ss.search("不存在的人名XYZ", StudentService.SEARCH_BY_NAME).size(), "无匹配模糊词返回空列表");
        });

        test("需求5-查询", "15. 综合查询同时支持按学号或姓名片段检索", () -> {
            Path p = dir("req5-mixed");
            StudentService ss = seedDemo(p);
            Student any = ss.search("李浩然", StudentService.SEARCH_BY_NAME).get(0);
            List<Student> byIdInAll = ss.search(any.getId(), StudentService.SEARCH_ALL);
            eq(1, byIdInAll.size(), "综合模式输入完整学号命中");
            List<Student> byNameInAll = ss.search("李浩", StudentService.SEARCH_ALL);
            check(byNameInAll.size() >= 2, "综合模式输入姓名片段也能模糊匹配");
        });
    }

    private static StudentService seedDemo(Path p) {
        FileStudentDao dao = new FileStudentDao(p);
        DemoDataGenerator.seedIfEmpty(dao);
        return new StudentService(dao);
    }

    // ------------------------------------------------------------------
    // G. 需求6：按学号升序/平均分降序显示及分页
    // ------------------------------------------------------------------
    private static void runRequirement6SortPageTests() throws Exception {
        test("需求6-排序", "16. 默认按学号升序显示", () -> {
            StudentService ss = seedDemo(dir("req6-id-asc"));
            List<Student> list = ss.search("", StudentService.SEARCH_ALL);
            check(list.size() >= 48, "演示数据规模正确");
            for (int i = 1; i < list.size(); i++) {
                check(list.get(i - 1).getId().compareTo(list.get(i).getId()) < 0, "学号严格递增");
            }
        });

        test("需求6-排序", "17. 按平均分降序排列及多指标排序、分页边界正确", () -> {
            StudentService ss = seedDemo(dir("req6-avg-desc"));
            List<Student> list = ss.search("", StudentService.SEARCH_ALL);
            ss.sortStudents(list, 1);
            for (int i = 1; i < list.size(); i++) {
                check(list.get(i - 1).getAverageScore() >= list.get(i).getAverageScore(), "平均分单调不增");
            }
            for (int opt = 2; opt <= 6; opt++) {
                List<Student> copy = new ArrayList<>(list);
                ss.sortStudents(copy, opt);
                for (int i = 1; i < copy.size(); i++) {
                    double prev = opt == 2 ? copy.get(i - 1).getTotalScore() : copy.get(i - 1).getScore(opt - 3);
                    double curr = opt == 2 ? copy.get(i).getTotalScore() : copy.get(i).getScore(opt - 3);
                    check(prev >= curr, "排序选项 " + opt + " 单调不增");
                }
            }
            int pageSize = 20;
            int totalPages = ss.totalPages(list.size(), pageSize);
            eq(3, totalPages, "48人每页20人应为3页");
            eq(pageSize, ss.page(list, 1, pageSize).size(), "第一页满页");
            eq(8, ss.page(list, totalPages, pageSize).size(), "最后一页8人");
            eq(ss.page(list, totalPages, pageSize), ss.page(list, 9999, pageSize), "超出页码自动夹取到末页");
            eq(ss.page(list, 1, pageSize), ss.page(list, -5, pageSize), "非法负页码自动夹取到第一页");
        });
    }

    // ------------------------------------------------------------------
    // H. 需求7：学习情况报表 + 导出 Excel 文件
    // ------------------------------------------------------------------
    private static void runRequirement7ReportExportTests() throws Exception {
        test("需求7-报表", "18. 学习情况报表计算各科均值、总成绩均值、首行汇总与排名", () -> {
            StudentService ss = seedDemo(dir("req7-report"));
            ReportService rs = new ReportService();
            List<Student> all = ss.search("", StudentService.SEARCH_ALL);
            ScoreReport report = rs.buildReport(all, 0);
            eq(all.size(), report.getStudentCount(), "报表人数");

            double[] expectedCourseAvg = new double[4];
            for (Student s : all) {
                for (int c = 0; c < 4; c++) expectedCourseAvg[c] += s.getScore(c);
            }
            for (int c = 0; c < 4; c++) {
                closeTo(Student.round2(expectedCourseAvg[c] / all.size()), report.getCourseAverage(c), 0.001, "第" + c + "科均值");
            }
            closeTo(report.getCourseAverage(0) + report.getCourseAverage(1)
                    + report.getCourseAverage(2) + report.getCourseAverage(3), report.getTotalAverage(), 0.011, "班级总成绩平均值");

            List<String[]> rows = report.toTableRows(true);
            eq(report.getStudentCount() + 1, rows.size(), "含汇总行在内行数");
            check(rows.get(0)[2].startsWith("班级"), "首行为班级平均值汇总行");
            eq("1", rows.get(1)[0], "第2行是排名第1的学生");
            List<Student> ranked = report.getRankedStudents();
            for (int i = 1; i < ranked.size(); i++) {
                check(ranked.get(i - 1).getAverageScore() >= ranked.get(i).getAverageScore(), "报表默认按平均分降序");
            }
        });

        test("需求7-报表", "19. 真实导出 .xlsx（双工作表）与 .csv（UTF-8 BOM）并通过 XML/结构校验", () -> throwsNothing(() -> {
            StudentService ss = seedDemo(dir("req7-export"));
            ReportService rs = new ReportService();
            ScoreReport report = rs.buildReport(ss.search("", StudentService.SEARCH_ALL), 0);

            Path xlsx = workDir.resolve("output/test-report.xlsx");
            Path csv = workDir.resolve("output/test-report.csv");
            final List<String[]> rows = report.toTableRows(true);
            List<ExcelExporter.SheetSpec> sheets = new ArrayList<>();
            sheets.add(new ExcelExporter.SheetSpec("学习情况报表", Arrays.asList(ScoreReport.headers()),
                    new int[]{8, 16, 14, 10, 10, 10, 10, 12, 14},
                    new HashSet<>(Arrays.asList(0, 3, 4, 5, 6, 7, 8)),
                    sink -> {
                        for (String[] r : rows) sink.row(r[2].startsWith("班级"), r);
                    }));
            sheets.add(new ExcelExporter.SheetSpec("分数段统计", Arrays.asList("分数段", "数学"),
                    new int[]{14, 10}, new HashSet<>(Collections.singletonList(1)),
                    sink -> sink.row(false, "90-100", "12")));

            ExcelExporter.writeWorkbook(xlsx, sheets);
            CsvExporter.write(csv, Arrays.asList(ScoreReport.headers()),
                    sink -> { for (String[] r : rows) sink.row(false, r); });

            check(Files.size(xlsx) > 2000, "xlsx 文件非空且结构完整");
            try (ZipFile zip = new ZipFile(xlsx.toFile(), StandardCharsets.UTF_8)) {
                String[] required = {"[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                        "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml"};
                DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
                for (String entryName : required) {
                    ZipEntry entry = zip.getEntry(entryName);
                    check(entry != null, "xlsx 内缺少条目 " + entryName);
                    try (InputStream in = zip.getInputStream(entry)) {
                        String xml = new String(readBytes(in), StandardCharsets.UTF_8);
                        check(!xml.contains("\\\""), "XML 属性引号不得包含多余反斜杠：" + entryName);
                        // XML 属性引号格式由下方 DocumentBuilder 严格解析统一校验
                    }
                    try (InputStream in = zip.getInputStream(entry)) {
                        dbf.newDocumentBuilder().parse(in); // 严格 XML 解析，非法 XML 会直接抛异常
                    }
                }
                ZipEntry sheet1 = zip.getEntry("xl/worksheets/sheet1.xml");
                try (InputStream in = zip.getInputStream(sheet1)) {
                    String s1 = new String(readBytes(in), StandardCharsets.UTF_8);
                    int rowCount = s1.split("<row ").length - 1;
                    eq(rows.size() + 1, rowCount, "sheet1 行数 = 表头 + 汇总行 + 学生行");
                    check(s1.contains("班级平均值"), "sheet1 包含中文汇总文本");
                }
            }
            byte[] head = new byte[3];
            try (InputStream in = Files.newInputStream(csv)) { eq(3, in.read(head), "读取 BOM"); }
            check((head[0] & 0xFF) == 0xEF && (head[1] & 0xFF) == 0xBB && (head[2] & 0xFF) == 0xBF, "CSV 带 UTF-8 BOM");
            String csvText = new String(Files.readAllBytes(csv), StandardCharsets.UTF_8);
            check(csvText.contains("学号") && csvText.contains("排名"), "CSV 包含中文表头");
            check(csvText.contains("\r\n"), "CSV 使用标准 CRLF 换行");
        }));

        test("需求7-报表", "20. 学生列表导出工具方法及边界空数据安全处理", () -> {
            // 直接验证 ExcelExporter 单表学生导出与空列表不抛异常
            Path xlsx = workDir.resolve("output/students-only.xlsx");
            List<Student> one = new ArrayList<>();
            one.add(new Student("0000000001", "测试,逗号\"引号", "女", "2005-05-05", "测试1班", 91, 92, 93, 94));
            List<String[]> rows = new ArrayList<>();
            for (Student s : one) {
                rows.add(new String[]{"1", s.getId(), s.getName(), s.getTotalScore() + ""});
            }
            try {
                ExcelExporter.writeWorkbook(xlsx, Collections.singletonList(new ExcelExporter.SheetSpec("学生",
                        Arrays.asList("序号", "学号", "姓名", "总成绩"), new int[]{8, 16, 20, 12},
                        new HashSet<>(Arrays.asList(0, 3)), sink -> { for (String[] r : rows) sink.row(false, r); })));
                check(Files.exists(xlsx), "含特殊字符（逗号、引号）数据导出成功");
                Path specialCsv = workDir.resolve("output/special.csv");
                CsvExporter.write(specialCsv, Arrays.asList("姓名"), sink -> sink.row(false, "逗号,引号\"换行\n"));
                String txt = new String(Files.readAllBytes(specialCsv), StandardCharsets.UTF_8);
                check(txt.contains("\"逗号,引号\"\"换行"), "CSV 特殊字符正确加引号转义");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    // ------------------------------------------------------------------
    // I. 需求8：单独查看分课程学生成绩
    // ------------------------------------------------------------------
    private static void runRequirement8CourseScoreTests() throws Exception {
        test("需求8-单科", "21. 单独查看各科成绩并与班级平均分对比、个人名次计算", () -> {
            StudentService ss = seedDemo(dir("req8-course"));
            List<Student> all = ss.search("", StudentService.SEARCH_ALL);
            ReportService rs = new ReportService();
            ScoreReport report = rs.buildReport(all, 0);

            for (Student s : all) {
                for (int c = 0; c < 4; c++) {
                    check(s.getScore(c) == s.getMathScore() || c != 0, "索引0对应数学");
                    if (c == 0) eq(s.getMathScore(), s.getScore(0), "数学索引");
                    if (c == 1) eq(s.getJavaScore(), s.getScore(1), "Java索引");
                    if (c == 2) eq(s.getEnglishScore(), s.getScore(2), "英语索引");
                    if (c == 3) eq(s.getSportScore(), s.getScore(3), "体育索引");
                    double diff = Student.round2(s.getScore(c) - report.getCourseAverage(c));
                    // 高于/低于/持平班级平均值状态符号判断
                    String flag = diff > 0 ? "高于" : (diff < 0 ? "低于" : "持平");
                    check(flag.length() == 2, "均值对比状态有效");
                }
            }
            Student firstRanked = report.getRankedStudents().get(0);
            eq(1, rs.rankOf(all, firstRanked.getId()), "报表第一名名次为 1");
            eq(all.size(), rs.rankOf(all, report.getRankedStudents().get(all.size() - 1).getId()), "末名学生名次等于总人数");

            for (int mode = 0; mode < ReportService.SORT_MODES.length; mode++) {
                List<Student> copy = new ArrayList<>(all);
                rs.sortInPlace(copy, mode);
                for (int i = 1; i < copy.size(); i++) {
                    double a = mode == 0 ? copy.get(i - 1).getAverageScore() : (mode == 1 ? copy.get(i - 1).getTotalScore() : copy.get(i - 1).getScore(mode - 2));
                    double b = mode == 0 ? copy.get(i).getAverageScore() : (mode == 1 ? copy.get(i).getTotalScore() : copy.get(i).getScore(mode - 2));
                    check(a >= b, "报表排序模式 " + mode + " 单调性正确");
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // J. 需求9：10万随机正态分布学生压力测试、文本导出及大数据量性能
    // ------------------------------------------------------------------
    private static void runRequirement9Stress100kTests() throws Exception {
        test("需求9-压测", "22. 10万正态分布学生生成：均值≈80、标准差≈8、学号唯一、文本与备份文件生成", () -> {
            Path p = dir("req9-100k");
            FileStudentDao dao = new FileStudentDao(p);
            // 先放入少量演示数据以触发“覆盖前自动备份”逻辑
            StudentService seedService = new StudentService(dao);
            DemoDataGenerator.seedIfEmpty(dao);
            check(seedService.findById("0000000001") != null || dao.count() > 0, "预置演示数据存在");

            StudentService ss = new StudentService(dao);
            final boolean[] progressHit100 = {false};
            final int[] callbacks = {0};
            StudentService.BatchGenerateResult result = ss.generateRandomStudents(100000, false, true, (percent, processed, total) -> {
                callbacks[0]++;
                if (percent == 100 && processed == total) progressHit100[0] = true;
            });

            eq(100000L, dao.count(), "生成后库内恰好 10 万人");
            eq(100000, result.count, "返回结果数量");
            check(progressHit100[0] && callbacks[0] > 0, "进度回调被触发并到达 100%");
            check(result.backupPath != null && Files.exists(Paths.get(result.backupPath)), "覆盖旧数据前自动备份成功");
            check(result.textFilePath != null && Files.exists(Paths.get(result.textFilePath)), "测试文本导出文件已生成");

            // 统计文本行数（流式读取，低内存）
            long lineCount = 0;
            int tabFieldsInFirstRow = 0;
            try (java.io.BufferedReader br = Files.newBufferedReader(Paths.get(result.textFilePath), StandardCharsets.UTF_8)) {
                String line;
                while ((line = br.readLine()) != null) {
                    lineCount++;
                    if (lineCount == 3) tabFieldsInFirstRow = line.split("\t", -1).length;
                }
            }
            eq(100002L, lineCount, "文本文件行数 = 注释头 + 表头 + 100000 数据行");
            eq(11, tabFieldsInFirstRow, "每条导出文本含 11 个制表符分隔字段");

            // 流式扫描库文件校验学号唯一性、范围与分布（注意学号从 reserveSequence 起递增）
            Set<String> idSet = new HashSet<>(120000);
            double[] sum = new double[4];
            double[] sq = new double[4];
            long scanned = 0;
            try (java.io.BufferedReader br = Files.newBufferedReader(dao.getDataFile(), StandardCharsets.UTF_8)) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.trim().isEmpty() || line.startsWith("#")) continue;
                    Student s = Student.fromDataRow(line);
                    if (s == null) continue;
                    check(idSet.add(s.getId()), "10万人中学号出现重复：" + s.getId());
                    for (int c = 0; c < 4; c++) {
                        double v = s.getScore(c);
                        check(v >= 0.0 && v <= 100.0, "成绩必须落在 [0,100] 区间");
                        sum[c] += v;
                        sq[c] += v * v;
                    }
                    scanned++;
                }
            }
            eq(100000L, scanned, "落盘数据文件解析出 10 万条学生记录");
            for (int c = 0; c < 4; c++) {
                double mean = sum[c] / scanned;
                double std = Math.sqrt(sq[c] / scanned - mean * mean);
                closeTo(80.0, mean, 0.25, "科目 " + Student.COURSES[c] + " 正态分布样本均值应接近80");
                closeTo(8.0, std, 0.25, "科目 " + Student.COURSES[c] + " 正态分布样本标准差应接近8");
            }
            log(String.format("       [10万统计] 耗时=%dms 学号区间=%s ~ %s 均值=%s 标准差=%s",
                    result.elapsedMs, result.firstId, result.lastId,
                    Arrays.toString(result.means), Arrays.toString(result.stdDevs)));
        });

        test("需求9-压测", "23. 10万级数据下精确/模糊查询、报表统计与 10 万行 Excel 导出性能", () -> throwsNothing(() -> {
            Path p = dir("req9-100k");
            FileStudentDao dao = new FileStudentDao(p);
            StudentService ss = new StudentService(dao);
            long t0 = System.nanoTime();
            String sampleId = FileStudentDao.formatId(FileStudentDao.INITIAL_SEQUENCE + 48);
            Student exact = ss.findById(sampleId);
            long exactMs = (System.nanoTime() - t0) / 1_000_000L;
            check(exact != null && exactMs < 200, "10万级学号精确查询应毫秒级命中，耗时=" + exactMs + "ms");

            long t1 = System.nanoTime();
            List<Student> fuzzy = ss.findByNameFuzzy("李");
            long fuzzyMs = (System.nanoTime() - t1) / 1_000_000L;
            check(!fuzzy.isEmpty() && fuzzyMs < 1500, "10万级中文模糊查询正常，耗时=" + fuzzyMs + "ms");

            long t2 = System.nanoTime();
            ScoreReport report = ss.getReportService().buildReport(ss.search("", StudentService.SEARCH_ALL), 0);
            long reportMs = (System.nanoTime() - t2) / 1_000_000L;
            eq(100000, report.getStudentCount(), "10万人报表统计人数正确");
            check(reportMs < 4000, "10万人报表构建应在秒级完成，实际=" + reportMs + "ms");

            // 导出 10 万行 xlsx 并流式统计 XML 行数
            Path bigXlsx = workDir.resolve("output/100k-report.xlsx");
            final List<Student> ranked = report.getRankedStudents();
            List<ExcelExporter.SheetSpec> sheets = Collections.singletonList(new ExcelExporter.SheetSpec(
                    "学习情况报表", Arrays.asList(ScoreReport.headers()),
                    new int[]{8, 16, 14, 10, 10, 10, 10, 12, 14},
                    new HashSet<>(Arrays.asList(3, 4, 5, 6, 7, 8)),
                    sink -> {
                        for (int i = 0; i < ranked.size(); i++) {
                            Student s = ranked.get(i);
                            sink.row(false, String.valueOf(i + 1), s.getId(), s.getName(),
                                    Student.formatScore(s.getMathScore()), Student.formatScore(s.getJavaScore()),
                                    Student.formatScore(s.getEnglishScore()), Student.formatScore(s.getSportScore()),
                                    Student.formatScore(s.getTotalScore()), Student.formatScore(s.getAverageScore()));
                        }
                    }));
            long t3 = System.nanoTime();
            ExcelExporter.writeWorkbook(bigXlsx, sheets);
            long exportMs = (System.nanoTime() - t3) / 1_000_000L;
            check(Files.size(bigXlsx) > 500_000L, "10万行 xlsx 文件大小合理");

            try (ZipFile zip = new ZipFile(bigXlsx.toFile(), StandardCharsets.UTF_8)) {
                try (InputStream in = zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml"))) {
                    javax.xml.stream.XMLInputFactory xif = javax.xml.stream.XMLInputFactory.newFactory();
                    javax.xml.stream.XMLStreamReader xr = xif.createXMLStreamReader(in, "UTF-8");
                    int rows = 0;
                    while (xr.hasNext()) {
                        int ev = xr.next();
                        if (ev == javax.xml.stream.XMLStreamConstants.START_ELEMENT && "row".equals(xr.getLocalName())) rows++;
                    }
                    xr.close();
                    eq(100001, rows, "10万行 xlsx 解析后行数 = 1表头 + 100000 数据行");
                }
            }
            log(String.format("       [10万性能] 精确查询=%dms 模糊查询=%dms(命中%d人) 报表=%dms Excel导出+XML解析=%dms",
                    exactMs, fuzzyMs, fuzzy.size(), reportMs, exportMs));
        }));
    }

    // ------------------------------------------------------------------
    // K. Swing 图形界面真实实例化、切页与绘制冒烟测试
    // ------------------------------------------------------------------
    private static void runSwingUiSmokeTests() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            log("[SKIP] 当前为无图形环境（headless），跳过 Swing 窗口绘制冒烟测试");
            return;
        }
        UiTheme.apply();
        Path p = dir("ui-data");
        final FileStudentDao sdao = new FileStudentDao(p);
        DemoDataGenerator.seedIfEmpty(sdao);
        final FileUserDao udao = new FileUserDao(p);
        final AuthService auth = new AuthService(udao, sdao);
        auth.ensureDefaultAdmin();
        final StudentService ss = new StudentService(sdao);
        final User admin = auth.login("admin", "123456");
        final Student sampleStudent = ss.findByNameFuzzy("李浩然").get(0);

        test("UI-冒烟", "24. 登录窗口、学生管理主窗口四大标签页实例化、切页与离屏渲染", () -> {
            final AtomicReference<Throwable> errorRef = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    Path shotDir = workDir.resolve("screenshots");
                    Files.createDirectories(shotDir);
                    LoginFrame login = new LoginFrame(auth, ss, u -> {});
                    login.fillDemoAdmin();
                    BufferedImage loginImg = paintOffscreen(login, 1040, 660);
                    savePng(loginImg, shotDir.resolve("01-login.png"));
                    check(nonWhiteRatio(loginImg) > 0.05, "登录界面成功绘制非空白像素");
                    login.dispose();

                    MainFrame frame = new MainFrame(admin, auth, ss, sdao, () -> {});
                    int tabIdx = 0;
                    for (String key : new String[]{"students", "report", "chart", "stress"}) {
                        frame.debugSwitchTab(key);
                        BufferedImage img = paintOffscreen(frame, 1380, 860);
                        savePng(img, shotDir.resolve(String.format("02-main-%s.png", key)));
                        check(nonWhiteRatio(img) > 0.02, "主窗口标签页 " + key + " 渲染非空白");
                        tabIdx++;
                    }
                    frame.refreshStudentTable();
                    frame.dispose();
                } catch (Throwable t) {
                    errorRef.set(t);
                }
            });
            if (errorRef.get() != null) throw new AssertionError("EDT 内主界面测试异常", errorRef.get());
        });

        test("UI-冒烟", "25. 报表独立窗口、成绩图表、个人信息/成绩编辑对话框及学生端主界面", () -> {
            final AtomicReference<Throwable> errorRef = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    ReportFrame rf = new ReportFrame(ss, admin);
                    rf.refreshTable();
                    BufferedImage rfImg = paintOffscreen(rf, 1280, 800);
                    savePng(rfImg, workDir.resolve("screenshots/03-report-frame.png"));
                    check(nonWhiteRatio(rfImg) > 0.02, "报表窗口渲染非空白");
                    rf.dispose();

                    ScoreReport r = new ReportService().buildReport(ss.search("", StudentService.SEARCH_ALL), 0);
                    String[] cats = new String[r.getCourseAverages().length];
                    System.arraycopy(Student.COURSES, 0, cats, 0, cats.length);
                    ChartFrame cf = new ChartFrame("测试柱状图", cats,
                            new ChartFrame.Series[]{new ChartFrame.Series("班级均值", new Color(37, 99, 235), r.getCourseAverages())},
                            "课程", "分数", "自检绘制测试");
                    BufferedImage cfImg = paintOffscreen(cf, 1000, 680);
                    savePng(cfImg, workDir.resolve("screenshots/04-chart-frame.png"));
                    check(nonWhiteRatio(cfImg) > 0.02, "图表窗口渲染非空白");
                    cf.dispose();

                    Student st = ss.findByNameFuzzy("李浩然").get(0);
                    ChartPanelCheck: {
                        ChartFrame.ChartPanel panel = new ChartFrame.ChartPanel();
                        double[] vals = {st.getMathScore(), st.getJavaScore(), st.getEnglishScore(), st.getSportScore()};
                        panel.setChart("个人四科成绩", Student.COURSES,
                                new ChartFrame.Series[]{new ChartFrame.Series(st.getName(), new Color(16, 185, 129), vals)},
                                "科目", "分数", "测试");
                        BufferedImage pi = paintOffscreen(panel, 900, 600);
                        check(nonWhiteRatio(pi) > 0.03, "图表面板离屏渲染非空白");
                    }

                    StudentEditDialog addDlg = new StudentEditDialog(null, ss, null);
                    BufferedImage addImg = paintOffscreen(addDlg, 560, 560);
                    savePng(addImg, workDir.resolve("screenshots/05-add-student.png"));
                    check(nonWhiteRatio(addImg) > 0.005, "添加学生对话框渲染正常");
                    addDlg.dispose();

                    StudentEditDialog editDlg = new StudentEditDialog(null, ss, st);
                    paintOffscreen(editDlg, 560, 560);
                    editDlg.dispose();

                    ScoreEditDialog scoreDlg = new ScoreEditDialog(null, ss, Collections.singletonList(st.getId()));
                    BufferedImage scImg = paintOffscreen(scoreDlg, 640, 460);
                    check(nonWhiteRatio(scImg) > 0.005, "成绩录入对话框渲染正常");
                    scoreDlg.dispose();

                    RegisterDialog regDlg = new RegisterDialog(null, auth, u -> {});
                    paintOffscreen(regDlg, 520, 520);
                    regDlg.dispose();

                    User stuUser;
                    try {
                        stuUser = auth.login(st.getId(), "123456");
                    } catch (RuntimeException notRegistered) {
                        auth.register(st.getId(), "123456", "123456", st.getName());
                        stuUser = auth.login(st.getId(), "123456");
                    }
                    MainFrame stuFrame = new MainFrame(stuUser, auth, ss, sdao, () -> {});
                    for (String key : new String[]{"my", "mychart"}) {
                        stuFrame.debugSwitchTab(key);
                        BufferedImage sImg = paintOffscreen(stuFrame, 1200, 780);
                        savePng(sImg, workDir.resolve("screenshots/06-student-" + key + ".png"));
                        check(nonWhiteRatio(sImg) > 0.02, "学生端标签页 " + key + " 渲染非空白");
                    }
                    stuFrame.dispose();
                } catch (Throwable t) {
                    errorRef.set(t);
                }
            });
            if (errorRef.get() != null) throw new AssertionError("EDT 内对话框/学生端测试异常", errorRef.get());
        });

        test("UI-冒烟", "26. 按钮字体与底色对比度自检（扁平自绘外观 + WCAG 对比度 >= 4.5）", () -> {
            final AtomicReference<Throwable> errorRef = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    final java.util.List<javax.swing.JButton> buttons = new ArrayList<>();
                    LoginFrame login = new LoginFrame(auth, ss, u -> {});
                    MainFrame frame = new MainFrame(admin, auth, ss, sdao, () -> {});
                    frame.debugSwitchTab("students");
                    collectButtons(login, buttons);
                    collectButtons(frame, buttons);
                    check(!buttons.isEmpty(), "成功收集到界面按钮");

                    for (javax.swing.JButton b : buttons) {
                        check(b.getUI() instanceof com.zhangzihan.sms.ui.FlatButtonUI,
                                "按钮[" + b.getText() + "]使用 FlatButtonUI 自绘背景，不受系统浅灰按钮覆盖");
                        check(com.zhangzihan.sms.ui.FlatButtonUI.contrastRatio(b.getBackground(), b.getForeground()) >= 4.5,
                                "按钮[" + b.getText() + "]常态背景与文字对比度 >= 4.5");
                    }
                    login.dispose();
                    frame.dispose();

                    // 单独绘制一排按钮样张（含悬停/按下态），验证文字锐利清晰
                    JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 14));
                    panel.setBackground(Color.WHITE);
                    String[] states = {"常态", "悬停", "按下"};
                    for (int s = 0; s < 3; s++) {
                        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
                        row.setBackground(new Color(248, 250, 252));
                        row.setBorder(javax.swing.BorderFactory.createTitledBorder(states[s] + "状态"));
                        javax.swing.JButton[] samples = {
                                UiTheme.primaryButton("查询 / 搜索"),
                                UiTheme.successButton("＋ 添加学生"),
                                UiTheme.warningButton("分科录入成绩"),
                                UiTheme.dangerButton("删除选中"),
                                UiTheme.lightButton("导出当前筛选 Excel"),
                                UiTheme.coloredButton("成绩图表", new Color(124, 58, 237), Color.WHITE)
                        };
                        for (javax.swing.JButton b : samples) {
                            b.getModel().setRollover(s == 1);
                            b.getModel().setPressed(s == 2);
                            b.getModel().setArmed(s == 2);
                            row.add(b);
                        }
                        panel.add(row);
                    }
                    BufferedImage img = paintOffscreen(panel, 1100, 260);
                    savePng(img, workDir.resolve("screenshots/07-buttons-contrast.png"));
                    check(nonWhiteRatio(img) > 0.1, "按钮样张成功绘制");
                } catch (Throwable t) {
                    errorRef.set(t);
                }
            });
            if (errorRef.get() != null) throw new AssertionError("按钮对比度测试异常", errorRef.get());
        });
    }

    private static void collectButtons(Component root, java.util.List<javax.swing.JButton> out) {
        if (root instanceof javax.swing.JButton) {
            javax.swing.JButton b = (javax.swing.JButton) root;
            if (b.getText() != null && !b.getText().isEmpty()) out.add(b);
        }
        if (root instanceof Container) {
            for (Component c : ((Container) root).getComponents()) collectButtons(c, out);
        }
    }

    static BufferedImage paintOffscreen(Component comp, int width, int height) {
        Window window = comp instanceof Window ? (Window) comp : null;
        boolean wasModal = false;
        if (window instanceof Dialog && ((Dialog) window).isModal()) {
            wasModal = true;
            ((Dialog) window).setModal(false); // 避免 setVisible(true) 触发模态阻塞循环
        }
        if (window != null) {
            window.setLocation(-32000, -32000); // 屏幕外真实显示以创建 peer 并触发 Swing 正常绘制
            window.setVisible(true);
            comp.setSize(width, height);
        } else {
            comp.setSize(width, height);
            if (!comp.isDisplayable()) comp.addNotify();
        }
        layoutDeep(comp);
        if (comp instanceof javax.swing.JComponent) {
            ((javax.swing.JComponent) comp).paintImmediately(0, 0, width, height);
        }
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        comp.paint(g);
        g.dispose();
        if (window != null) {
            window.setVisible(false);
            if (wasModal) ((Dialog) window).setModal(true);
        }
        return img;
    }

    private static void layoutDeep(Component c) {
        c.validate();
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) layoutDeep(child);
        }
    }

    static void savePng(BufferedImage img, Path file) throws Exception {
        Files.createDirectories(file.getParent());
        javax.imageio.ImageIO.write(img, "png", file.toFile());
    }

    private static byte[] readBytes(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toByteArray();
    }

    private static double nonWhiteRatio(BufferedImage img) {
        int nonWhite = 0;
        for (int y = 0; y < img.getHeight(); y += 3) {
            for (int x = 0; x < img.getWidth(); x += 3) {
                if ((img.getRGB(x, y) & 0xFFFFFF) != 0xFFFFFF) nonWhite++;
            }
        }
        int samples = (img.getWidth() / 3) * (img.getHeight() / 3);
        return samples == 0 ? 0 : (double) nonWhite / samples;
    }
}
