package com.zhangzihan.sms.service;

import com.zhangzihan.sms.dao.FileStudentDao;
import com.zhangzihan.sms.dao.StudentDao;
import com.zhangzihan.sms.model.Student;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 演示数据初始化器：首次启动生成 48 条贴近真实课堂的中文学生数据，
 * 特意包含同名学生“李浩然”与作者“张子涵”，方便演示模糊查询、同名同时显示等场景。
 *
 * @author 张子涵
 */
public final class DemoDataGenerator {
    private static final String[] NAMES = {
            "张子涵", "李浩然", "王雨桐", "陈俊杰", "刘欣怡", "杨晨曦", "赵子轩", "黄思远",
            "周梓萱", "吴宇航", "徐若曦", "孙浩然", "胡佳琪", "朱天佑", "高语嫣", "林知夏",
            "何沐阳", "郭博文", "马雅琪", "罗瑞霖", "梁听澜", "宋一诺", "郑浩然", "谢婉清",
            "韩明轩", "唐可欣", "冯子墨", "于诗涵", "董嘉怡", "萧景行", "程亦凡", "曹梦瑶",
            "袁浩宇", "邓紫萱", "许文博", "李浩然", "沈念安", "曾宪梓", "彭清越", "吕思源",
            "苏晚晴", "卢正阳", "蒋依依", "蔡卓凡", "贾静姝", "丁亦然", "魏莱", "薛文博"
    };
    private static final String[] CLASSES = {"计算机2401", "软件2402", "网络2403"};

    private DemoDataGenerator() {
    }

    public static int seedIfEmpty(StudentDao dao) {
        if (dao.count() > 0) {
            return 0;
        }
        dao.beginBatch();
        try {
            long start = dao.reserveSequence(NAMES.length);
            Random random = new Random(20261223L);
            List<Student> list = new ArrayList<Student>();
            for (int i = 0; i < NAMES.length; i++) {
                String id = FileStudentDao.formatId(start + i);
                String gender = (i % 3 == 2 || i % 5 == 2) ? "女" : "男";
                if (i == 0) gender = "男";
                LocalDate birth = LocalDate.of(2005, 1, 1).plusDays(random.nextInt(900));
                String birthStr = birth.format(DateTimeFormatter.ISO_LOCAL_DATE);
                String cls = CLASSES[i % CLASSES.length];
                double math = score(random, i == 0 ? 92 : 80);
                double javaScore = score(random, i == 0 ? 96 : 81);
                double english = score(random, i == 0 ? 88 : 79);
                double sport = score(random, i == 0 ? 90 : 82);
                list.add(new Student(id, NAMES[i], gender, birthStr, cls, math, javaScore, english, sport));
            }
            dao.writeStudents(list);
            return list.size();
        } finally {
            dao.endBatch();
        }
    }

    /** 清空后重新生成标准演示数据（先在磁盘备份原数据） */
    public static int resetToDemoData(StudentDao dao) {
        dao.backupDataFile();
        dao.beginBatch();
        try {
            dao.clearAll();
        } finally {
            dao.endBatch();
        }
        // 重置游标使演示学号重新从 2026000001 开始（仅恢复演示场景使用）
        dao.resetSequence(com.zhangzihan.sms.dao.FileStudentDao.INITIAL_SEQUENCE);
        return seedIfEmpty(dao);
    }

    private static double score(Random r, int mean) {
        double u1 = Math.max(1e-9, r.nextDouble());
        double u2 = r.nextDouble();
        double z = Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
        double v = mean + 7.0 * z;
        v = Math.max(42, Math.min(100, v));
        return Student.round2(v);
    }
}
