package com.zhangzihan.sms.util;

/**
 * 流式表格行输出接口：导出 10 万行 Excel/CSV 时边生成边写盘，内存占用 O(1)。
 *
 * @author 张子涵
 */
public final class RowStream {
    private RowStream() {
    }

    @FunctionalInterface
    public interface RowSink {
        void row(boolean summaryStyle, String... values) throws Exception;
    }

    @FunctionalInterface
    public interface RowSource {
        void writeTo(RowSink sink) throws Exception;
    }
}
