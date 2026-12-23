package com.zhangzihan.sms.dao;

import com.zhangzihan.sms.model.Student;
import com.zhangzihan.sms.util.AtomicFiles;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 基于本地 UTF-8 文本快照的学生 DAO 实现。
 * 特点：内存索引（HashMap/LinkedHashMap）保证 O(1) 按学号查询，全量数据用原子文件落盘，
 * 支持批量写入模式与 10 万级数据高速读写。
 *
 * @author 张子涵
 */
public class FileStudentDao implements StudentDao {
    public static final long INITIAL_SEQUENCE = 2026000001L;
    private static final String FILE_HEADER = "# student-management-system v1 (UTF-8, author: 张子涵)";

    private final Path dataDir;
    private final Path dataFile;
    private final Path sequenceFile;
    private final Map<String, Student> store = new LinkedHashMap<String, Student>();

    private long nextSequence = INITIAL_SEQUENCE;
    private int batchDepth = 0;
    private boolean dirty = false;

    public FileStudentDao(Path dataDir) {
        this.dataDir = dataDir;
        this.dataFile = dataDir.resolve("students.tsv");
        this.sequenceFile = dataDir.resolve("sequence.properties");
        loadFromDisk();
        loadSequence();
    }

    private void loadFromDisk() {
        store.clear();
        if (!Files.exists(dataFile)) {
            return;
        }
        int badLines = 0;
        try (BufferedReader reader = Files.newBufferedReader(dataFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) {
                    continue;
                }
                try {
                    Student s = Student.fromDataRow(line);
                    store.put(s.getId(), copy(s));
                } catch (RuntimeException ex) {
                    badLines++;
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取学生数据文件失败：" + dataFile, e);
        }
        if (badLines > 0) {
            System.err.println("警告：跳过 " + badLines + " 行损坏的学生数据记录。");
        }
    }

    private void loadSequence() {
        long maxExisting = INITIAL_SEQUENCE - 1;
        for (String id : store.keySet()) {
            try {
                long v = Long.parseLong(id);
                if (v > maxExisting) {
                    maxExisting = v;
                }
            } catch (NumberFormatException ignored) {
                // 非数字学号不影响序列推进
            }
        }
        nextSequence = Math.max(nextSequence, maxExisting + 1);
        if (Files.exists(sequenceFile)) {
            Properties p = new Properties();
            try (BufferedReader reader = Files.newBufferedReader(sequenceFile, StandardCharsets.UTF_8)) {
                p.load(reader);
                long saved = Long.parseLong(p.getProperty("nextSequence", "0").trim());
                if (saved > nextSequence) {
                    nextSequence = saved;
                }
            } catch (Exception ignored) {
                // 若游标文件损坏则使用根据现有最大ID推算的安全值
            }
        }
        saveSequence();
    }

    private void saveSequence() {
        final Properties p = new Properties();
        p.setProperty("nextSequence", String.valueOf(nextSequence));
        p.setProperty("comment", "Student ID sequence - never reuse deleted IDs");
        try {
            AtomicFiles.writeAtomically(sequenceFile, writer -> p.store(writer, "SMS sequence"));
        } catch (IOException e) {
            throw new IllegalStateException("保存学号序列失败", e);
        }
    }

    @Override
    public synchronized boolean writeStudent(Student student) {
        validateNotNull(student);
        if (store.containsKey(student.getId())) {
            return false;
        }
        store.put(student.getId(), copy(student));
        dirty = true;
        flushIfNeeded();
        return true;
    }

    @Override
    public synchronized boolean writeStudents(Collection<Student> students) {
        for (Student s : students) {
            validateNotNull(s);
            store.put(s.getId(), copy(s));
        }
        if (!students.isEmpty()) {
            dirty = true;
            flushIfNeeded();
        }
        return true;
    }

    @Override
    public synchronized Student readStudent(String name) {
        if (name == null) {
            return null;
        }
        for (Student s : store.values()) {
            if (s.getName().equals(name)) {
                return copy(s);
            }
        }
        return null;
    }

    @Override
    public synchronized boolean delete(String id) {
        if (id == null || store.remove(id) == null) {
            return false;
        }
        dirty = true;
        flushIfNeeded();
        return true;
    }

    @Override
    public synchronized boolean deleteAll(Collection<String> ids) {
        boolean changed = false;
        for (String id : ids) {
            if (store.remove(id) != null) {
                changed = true;
            }
        }
        if (changed) {
            dirty = true;
            flushIfNeeded();
        }
        return changed;
    }

    @Override
    public synchronized Student findStudentById(String id) {
        Student s = id == null ? null : store.get(id);
        return s == null ? null : copy(s);
    }

    @Override
    public synchronized List<Student> findStudentByName(String name) {
        List<Student> result = new ArrayList<Student>();
        if (name == null || name.isEmpty()) {
            return result;
        }
        String key = name.toLowerCase(java.util.Locale.CHINA);
        for (Student s : store.values()) {
            if (s.getName().toLowerCase(java.util.Locale.CHINA).contains(key)) {
                result.add(copy(s));
            }
        }
        return result;
    }

    @Override
    public synchronized List<Student> displayAllStudent() {
        List<Student> result = new ArrayList<Student>(store.size());
        for (Student s : store.values()) {
            result.add(copy(s));
        }
        return result;
    }

    @Override
    public synchronized boolean update(Student student) {
        validateNotNull(student);
        if (!store.containsKey(student.getId())) {
            return false;
        }
        // 使用学生对象自带的不可变 id 作为键，杜绝修改学号
        store.put(student.getId(), copy(student));
        dirty = true;
        flushIfNeeded();
        return true;
    }

    @Override
    public synchronized void clearAll() {
        store.clear();
        dirty = true;
        flushIfNeeded();
    }

    @Override
    public synchronized long count() {
        return store.size();
    }

    @Override
    public synchronized String peekNextStudentId() {
        return formatId(nextSequence);
    }

    @Override
    public synchronized long reserveSequence(long count) {
        if (count <= 0) {
            throw new IllegalArgumentException("预分配数量必须大于0");
        }
        long start = nextSequence;
        nextSequence += count;
        saveSequence();
        return start;
    }

    @Override
    public synchronized void resetSequence(long startValue) {
        nextSequence = startValue;
        saveSequence();
    }

    @Override
    public synchronized void beginBatch() {
        batchDepth++;
    }

    @Override
    public synchronized void endBatch() {
        if (batchDepth == 0) {
            throw new IllegalStateException("endBatch 调用次数多于 beginBatch");
        }
        batchDepth--;
        if (batchDepth == 0) {
            flushNow();
        }
    }

    @Override
    public synchronized void flushNow() {
        if (!dirty && Files.exists(dataFile)) {
            return;
        }
        try {
            final List<Student> snapshot = new ArrayList<Student>(store.values());
            AtomicFiles.writeAtomically(dataFile, writer -> {
                writer.write(FILE_HEADER);
                writer.newLine();
                for (Student s : snapshot) {
                    writer.write(s.toDataRow());
                    writer.newLine();
                }
            });
            dirty = false;
        } catch (IOException e) {
            throw new IllegalStateException("写入学生数据文件失败：" + dataFile, e);
        }
    }

    private void flushIfNeeded() {
        if (batchDepth == 0) {
            flushNow();
        }
    }

    @Override
    public String backupDataFile() {
        flushNow();
        if (!Files.exists(dataFile)) {
            return null;
        }
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
        Path backup = dataDir.resolve("backup").resolve("students_" + stamp + ".tsv");
        try {
            Files.createDirectories(backup.getParent());
            Files.copy(dataFile, backup);
            return backup.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new IllegalStateException("备份数据文件失败", e);
        }
    }

    public Path getDataFile() {
        return dataFile;
    }

    public Path getDataDir() {
        return dataDir;
    }

    public static String formatId(long seq) {
        return String.format(java.util.Locale.ROOT, "%010d", seq);
    }

    private static Student copy(Student s) {
        return new Student(s.getId(), s.getName(), s.getGender(), s.getBirthDate(), s.getClassName(),
                s.getMathScore(), s.getJavaScore(), s.getEnglishScore(), s.getSportScore());
    }

    private static void validateNotNull(Student s) {
        if (s == null || s.getId() == null || s.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("学生与学号不能为空");
        }
    }
}
