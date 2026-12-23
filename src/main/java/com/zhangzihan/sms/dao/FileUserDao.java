package com.zhangzihan.sms.dao;

import com.zhangzihan.sms.model.User;
import com.zhangzihan.sms.util.AtomicFiles;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 本地文件用户 DAO。
 *
 * @author 张子涵
 */
public class FileUserDao implements UserDao {
    private final Path userFile;
    private final Map<String, User> users = new LinkedHashMap<String, User>();

    public FileUserDao(Path dataDir) {
        this.userFile = dataDir.resolve("users.tsv");
        load();
    }

    private void load() {
        users.clear();
        if (!Files.exists(userFile)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(userFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) {
                    continue;
                }
                User u = User.fromDataRow(line);
                users.put(u.getUsername(), u);
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("读取用户数据失败：" + userFile, e);
        }
    }

    private void save() {
        try {
            AtomicFiles.writeAtomically(userFile, writer -> {
                writer.write("# sms users (PBKDF2 salted hash)");
                writer.newLine();
                for (User u : users.values()) {
                    writer.write(u.toDataRow());
                    writer.newLine();
                }
            });
        } catch (IOException e) {
            throw new IllegalStateException("保存用户数据失败", e);
        }
    }

    @Override
    public synchronized boolean insert(User user) {
        if (users.containsKey(user.getUsername())) {
            return false;
        }
        users.put(user.getUsername(), user);
        save();
        return true;
    }

    @Override
    public synchronized User findByUsername(String username) {
        return username == null ? null : users.get(username);
    }

    @Override
    public synchronized boolean update(User user) {
        if (!users.containsKey(user.getUsername())) {
            return false;
        }
        users.put(user.getUsername(), user);
        save();
        return true;
    }

    @Override
    public synchronized long count() {
        return users.size();
    }
}
