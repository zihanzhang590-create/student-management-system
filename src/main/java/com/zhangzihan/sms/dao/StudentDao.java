package com.zhangzihan.sms.dao;

import com.zhangzihan.sms.model.Student;

import java.util.Collection;
import java.util.List;

/**
 * 学生数据访问接口（DAO 模式，保留并扩展参考项目的核心方法签名）。
 *
 * @author 张子涵
 */
public interface StudentDao {
    /** 添加学生：学号已存在时返回 false，否则写入成功返回 true */
    boolean writeStudent(Student student);

    /** 批量写入学生（在批量块内只更新内存索引，endBatch 时一次性落盘） */
    boolean writeStudents(Collection<Student> students);

    /** 按姓名查找第一个学生（兼容参考项目接口） */
    Student readStudent(String name);

    /** 按学号删除 */
    boolean delete(String id);

    /** 兼容整型学号删除重载 */
    default boolean delete(int id) {
        return delete(String.valueOf(id));
    }

    boolean deleteAll(Collection<String> ids);

    /** 按学号精确查找 */
    Student findStudentById(String id);

    default Student findStudentById(int id) {
        return findStudentById(String.valueOf(id));
    }

    /** 按姓名模糊查找，同名或多个部分匹配学生一起返回 */
    List<Student> findStudentByName(String name);

    /** 查询全部学生 */
    List<Student> displayAllStudent();

    /** 修改学生信息与成绩：以 student.id 定位原记录，绝不改变学号 */
    boolean update(Student student);

    /** 清空全部学生数据 */
    void clearAll();

    /** 当前学生总数 */
    long count();

    /** 预取下一个将分配的学号（不消耗序号） */
    String peekNextStudentId();

    /** 预分配一段连续学号并持久化游标，返回起始序号 */
    long reserveSequence(long count);

    /** 重置学号游标（仅用于“恢复演示数据”场景） */
    void resetSequence(long startValue);

    /** 开始批量写入块（避免逐条全量落盘） */
    void beginBatch();

    /** 结束批量写入块并一次性原子落盘 */
    void endBatch();

    /** 立即将内存快照原子写入磁盘 */
    void flushNow();

    /** 创建当前数据文件的备份，返回备份文件绝对路径（无数据时返回 null） */
    String backupDataFile();

    /** 保留参考 DAO 的学习情况报表方法：在控制台打印汇总报表 */
    default void learningReport(List<Student> list) {
        System.out.println("学号          姓名        数学    Java    英语    体育    总成绩   平均分");
        for (Student s : list) {
            System.out.printf("%-12s %-10s %6.2f  %6.2f  %6.2f  %6.2f  %7.2f  %6.2f%n",
                    s.getId(), s.getName(), s.getMathScore(), s.getJavaScore(),
                    s.getEnglishScore(), s.getSportScore(), s.getTotalScore(), s.getAverageScore());
        }
    }
}
