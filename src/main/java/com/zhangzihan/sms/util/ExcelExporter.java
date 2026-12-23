package com.zhangzihan.sms.util;

import java.io.BufferedOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 纯 JDK 实现的流式 OOXML（.xlsx）写入器，无需 Apache POI 等第三方依赖。
 * 支持表头样式、千行级冻结窗格、数字两位小数格式、汇总行高亮、自适应列宽，
 * 10 万行也能低内存高速导出，可直接用 Microsoft Excel / WPS 打开。
 *
 * @author 张子涵
 */
public final class ExcelExporter {

    public static final class SheetSpec {
        public final String name;
        public final List<String> headers;
        public final int[] widths;
        public final Set<Integer> numericColumns;
        public final RowStream.RowSource source;

        public SheetSpec(String name, List<String> headers, int[] widths,
                         Set<Integer> numericColumns, RowStream.RowSource source) {
            this.name = name;
            this.headers = headers;
            this.widths = widths;
            this.numericColumns = numericColumns == null ? new HashSet<Integer>() : numericColumns;
            this.source = source;
        }
    }

    private ExcelExporter() {
    }

    public static void writeWorkbook(Path outputFile, List<SheetSpec> sheets) throws Exception {
        if (sheets == null || sheets.isEmpty()) {
            throw new IllegalArgumentException("至少需要一个工作表");
        }
        Path parent = outputFile.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);

        try (OutputStream fos = new BufferedOutputStream(Files.newOutputStream(outputFile), 1 << 16)) {
            ZipOutputStream zip = new ZipOutputStream(fos);
            zip.setLevel(Deflater.BEST_SPEED);

            putTextEntry(zip, "[Content_Types].xml", contentTypes(sheets.size()));
            putTextEntry(zip, "_rels/.rels", rootRels());
            putTextEntry(zip, "docProps/core.xml", coreProps());
            putTextEntry(zip, "docProps/app.xml", appProps(sheets.size()));
            putTextEntry(zip, "xl/workbook.xml", workbookXml(sheets));
            putTextEntry(zip, "xl/_rels/workbook.xml.rels", workbookRels(sheets.size()));
            putTextEntry(zip, "xl/styles.xml", stylesXml());

            for (int i = 0; i < sheets.size(); i++) {
                zip.putNextEntry(new ZipEntry("xl/worksheets/sheet" + (i + 1) + ".xml"));
                SheetSpec spec = sheets.get(i);
                writeSheetXml(zip, spec);
                zip.closeEntry();
            }
            zip.finish();
            zip.close();
        }
    }

    private static void writeSheetXml(final ZipOutputStream zip, final SheetSpec spec) throws Exception {
        java.io.Writer w = new java.io.OutputStreamWriter(new java.io.BufferedOutputStream(new OutputStream() {
            @Override public void write(int b) throws java.io.IOException { zip.write(b); }
            @Override public void write(byte[] b, int off, int len) throws java.io.IOException { zip.write(b, off, len); }
        }, 1 << 16), StandardCharsets.UTF_8);

        StringBuilder sb = new StringBuilder(32768);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sb.append("<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>");
        sb.append("<sheetFormatPr defaultRowHeight=\"21\"/>");
        sb.append("<cols>");
        int cols = Math.max(spec.headers.size(), spec.widths == null ? 0 : spec.widths.length);
        for (int c = 0; c < cols; c++) {
            int width = (spec.widths != null && c < spec.widths.length) ? spec.widths[c] : 12;
            sb.append("<col min=\"").append(c + 1).append("\" max=\"").append(c + 1)
                    .append("\" width=\"").append(width).append("\" customWidth=\"1\"/>");
        }
        sb.append("</cols><sheetData>");

        writeHeaderRow(sb, spec.headers);
        w.write(sb.toString());
        sb.setLength(0);
        w.flush();

        final int[] rowNum = {2};
        spec.source.writeTo(new RowStream.RowSink() {
            @Override
            public void row(boolean summaryStyle, String... values) throws Exception {
                int r = rowNum[0]++;
                StringBuilder rb = new StringBuilder(512);
                rb.append("<row r=\"").append(r).append("\">");
                for (int c = 0; c < spec.headers.size(); c++) {
                    String val = c < values.length ? values[c] : "";
                    String ref = colName(c) + r;
                    if (!summaryStyle && spec.numericColumns.contains(c) && isNumeric(val)) {
                        rb.append("<c r=\"").append(ref).append("\" s=\"3\"><v>").append(val.trim()).append("</v></c>");
                    } else {
                        int style = summaryStyle ? 4 : 2;
                        rb.append("<c r=\"").append(ref).append("\" s=\"").append(style)
                                .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                                .append(xmlEscape(val)).append("</t></is></c>");
                    }
                }
                rb.append("</row>");
                if (sb.length() + rb.length() >= 32768) {
                    w.write(sb.toString());
                    sb.setLength(0);
                }
                sb.append(rb);
            }
        });
        if (sb.length() > 0) {
            w.write(sb.toString());
            sb.setLength(0);
        }
        w.write("</sheetData><pageMargins left=\"0.7\" right=\"0.7\" top=\"0.75\" bottom=\"0.75\" header=\"0.3\" footer=\"0.3\"/></worksheet>");
        w.flush();
    }

    private static void writeHeaderRow(StringBuilder sb, List<String> headers) {
        sb.append("<row r=\"1\" ht=\"26\" customHeight=\"1\">");
        for (int c = 0; c < headers.size(); c++) {
            sb.append("<c r=\"").append(colName(c)).append("1\" s=\"1\" t=\"inlineStr\"><is><t>")
                    .append(xmlEscape(headers.get(c))).append("</t></is></c>");
        }
        sb.append("</row>");
    }

    private static boolean isNumeric(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty() || t.length() > 20) return false;
        try {
            Double.parseDouble(t);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static String colName(int index) {
        StringBuilder sb = new StringBuilder(4);
        int n = index + 1;
        while (n > 0) {
            int rem = (n - 1) % 26;
            sb.append((char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return sb.reverse().toString();
    }

    static String xmlEscape(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default:
                    if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static void putTextEntry(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String contentTypes(int sheetCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
          .append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
          .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
          .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
          .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
          .append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
          .append("<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>")
          .append("<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>");
        for (int i = 1; i <= sheetCount; i++) {
            sb.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
              .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        return sb.append("</Types>").toString();
    }

    private static String rootRels() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
                + "</Relationships>";
    }

    private static String coreProps() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" "
                + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\" "
                + "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                + "<dc:title>学生学习情况报表</dc:title><dc:creator>张子涵</dc:creator>"
                + "<cp:lastModifiedBy>张子涵</cp:lastModifiedBy></cp:coreProperties>";
    }

    private static String appProps(int sheetCount) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">"
                + "<Application>Student Management System by Zhang Zihan</Application>"
                + "<Sheets>" + sheetCount + "</Sheets></Properties>";
    }

    private static String workbookXml(List<SheetSpec> sheets) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
          .append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
          .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
        for (int i = 0; i < sheets.size(); i++) {
            String safeName = sheets.get(i).name.replaceAll("[\\[\\]\\*\\?/\\\\:]", "_");
            if (safeName.length() > 31) safeName = safeName.substring(0, 31);
            sb.append("<sheet name=\"").append(xmlEscape(safeName)).append("\" sheetId=\"").append(i + 1)
              .append("\" r:id=\"rId").append(i + 1).append("\"/>");
        }
        return sb.append("</sheets></workbook>").toString();
    }

    private static String workbookRels(int sheetCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
          .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 1; i <= sheetCount; i++) {
            sb.append("<Relationship Id=\"rId").append(i)
              .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
              .append(i).append(".xml\"/>");
        }
        sb.append("<Relationship Id=\"rId").append(sheetCount + 1)
          .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
        return sb.append("</Relationships>").toString();
    }

    private static String stylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<fonts count=\"3\">"
                + "<font><sz val=\"11\"/><name val=\"微软雅黑\"/></font>"
                + "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"微软雅黑\"/></font>"
                + "<font><b/><sz val=\"11\"/><color rgb=\"FF1E40AF\"/><name val=\"微软雅黑\"/></font>"
                + "</fonts>"
                + "<fills count=\"4\">"
                + "<fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF2563EB\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFDBEAFE\"/><bgColor indexed=\"64\"/></patternFill></fill>"
                + "</fills>"
                + "<borders count=\"2\">"
                + "<border><left/><right/><top/><bottom/><diagonal/></border>"
                + "<border><left style=\"thin\"><color rgb=\"FFD1D5DB\"/></left><right style=\"thin\"><color rgb=\"FFD1D5DB\"/></right>"
                + "<top style=\"thin\"><color rgb=\"FFD1D5DB\"/></top><bottom style=\"thin\"><color rgb=\"FFD1D5DB\"/></bottom><diagonal/></border>"
                + "</borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"5\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"
                + "<xf numFmtId=\"2\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"
                + "<xf numFmtId=\"2\" fontId=\"2\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\"/></xf>"
                + "</cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }
}
