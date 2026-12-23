package com.zhangzihan.sms.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * CSV 导出工具：写入 UTF-8 BOM，保证用 Excel/WPS 直接打开中文不乱码。
 *
 * @author 张子涵
 */
public final class CsvExporter {
    private CsvExporter() {
    }

    public static void write(Path file, final List<String> headers, final RowStream.RowSource source) throws Exception {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write('﻿');
            writeLine(w, headers.toArray(new String[0]));
            source.writeTo(new RowStream.RowSink() {
                @Override
                public void row(boolean summaryStyle, String... values) throws IOException {
                    writeLine(w, values);
                }
            });
        }
    }

    private static void writeLine(BufferedWriter w, String[] values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) w.write(',');
            w.write(escape(values[i]));
        }
        w.write("\r\n");
    }

    private static String escape(String value) {
        String v = value == null ? "" : value;
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
