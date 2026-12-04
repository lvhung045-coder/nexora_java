package com.nexora.util;

import com.nexora.model.Review;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Tiện ích tạo file Excel (.xlsx / Office Open XML) thuần Java không phụ thuộc thư viện ngoài.
 */
public final class ExcelExporter {

    private static final String[] REVIEW_HEADERS = {
        "STT", "Mã ĐG", "Mã SP", "Tên sản phẩm", "Khách hàng",
        "Email", "Số sao", "Đánh giá", "Nội dung bình luận", "Ngày đánh giá"
    };

    private static final double[] REVIEW_COL_WIDTHS = {
        7, 10, 10, 32, 24, 28, 10, 18, 48, 22
    };

    private ExcelExporter() {}

    /**
     * Xuất danh sách đánh giá sản phẩm ra mảng byte của file .xlsx.
     */
    public static byte[] exportReviews(List<Review> reviews) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            writeZipEntry(zos, "[Content_Types].xml", buildContentTypesXml());
            writeZipEntry(zos, "_rels/.rels", buildRootRelsXml());
            writeZipEntry(zos, "xl/workbook.xml", buildWorkbookXml("Danh gia san pham"));
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml());
            writeZipEntry(zos, "xl/styles.xml", buildStylesXml());
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", buildReviewsSheetXml(reviews));
        }
        return baos.toByteArray();
    }

    private static void writeZipEntry(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String buildReviewsSheetXml(List<Review> reviews) {
        StringBuilder sb = new StringBuilder(4096);
        int totalRows = 1 + (reviews != null ? reviews.size() : 0);
        String lastCol = colLetter(REVIEW_HEADERS.length - 1);

        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
          .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"")
          .append(" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
          .append("<dimension ref=\"A1:").append(lastCol).append(totalRows).append("\"/>")
          .append("<sheetViews><sheetView tabSelected=\"1\" workbookViewId=\"0\">")
          .append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
          .append("</sheetView></sheetViews>")
          .append("<sheetFormatPr defaultRowHeight=\"20\"/>")
          .append("<cols>");

        for (int i = 0; i < REVIEW_COL_WIDTHS.length; i++) {
            int colIdx = i + 1;
            sb.append("<col min=\"").append(colIdx).append("\" max=\"").append(colIdx)
              .append("\" width=\"").append(REVIEW_COL_WIDTHS[i]).append("\" customWidth=\"1\"/>");
        }
        sb.append("</cols><sheetData>");

        // Header row
        sb.append("<row r=\"1\" ht=\"26\" customHeight=\"1\">");
        for (int c = 0; c < REVIEW_HEADERS.length; c++) {
            appendStringCell(sb, colLetter(c) + "1", 1, REVIEW_HEADERS[c]);
        }
        sb.append("</row>");

        // Data rows
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        if (reviews != null) {
            for (int i = 0; i < reviews.size(); i++) {
                Review r = reviews.get(i);
                int rowNum = i + 2;
                boolean even = (i % 2 == 1);
                int textStyle = even ? 4 : 2;
                int numStyle = even ? 5 : 3;

                String productName = safeStr(r.getProductName(), "SP #" + r.getProductId());
                String fullname = safeStr(r.getFullname(), "Khách #" + r.getUserId());
                String email = safeStr(r.getEmail(), "");
                String starLabel = formatStarLabel(r.getStar());
                String content = safeStr(r.getContent(), "");
                String createdStr = r.getCreatedAt() != null ? sdf.format(r.getCreatedAt()) : "";

                sb.append("<row r=\"").append(rowNum).append("\">");
                appendNumberCell(sb, colLetter(0) + rowNum, numStyle, i + 1);
                appendNumberCell(sb, colLetter(1) + rowNum, numStyle, r.getId());
                appendNumberCell(sb, colLetter(2) + rowNum, numStyle, r.getProductId());
                appendStringCell(sb, colLetter(3) + rowNum, textStyle, productName);
                appendStringCell(sb, colLetter(4) + rowNum, textStyle, fullname);
                appendStringCell(sb, colLetter(5) + rowNum, textStyle, email);
                appendNumberCell(sb, colLetter(6) + rowNum, numStyle, r.getStar());
                appendStringCell(sb, colLetter(7) + rowNum, numStyle, starLabel);
                appendStringCell(sb, colLetter(8) + rowNum, textStyle, content);
                appendStringCell(sb, colLetter(9) + rowNum, numStyle, createdStr);
                sb.append("</row>");
            }
        }

        sb.append("</sheetData>")
          .append("<autoFilter ref=\"A1:").append(lastCol).append(totalRows).append("\"/>")
          .append("</worksheet>");
        return sb.toString();
    }

    private static void appendStringCell(StringBuilder sb, String ref, int styleIdx, String value) {
        sb.append("<c r=\"").append(ref).append("\" s=\"").append(styleIdx).append("\" t=\"inlineStr\">")
          .append("<is><t xml:space=\"preserve\">").append(escapeXml(value)).append("</t></is></c>");
    }

    private static void appendNumberCell(StringBuilder sb, String ref, int styleIdx, long value) {
        sb.append("<c r=\"").append(ref).append("\" s=\"").append(styleIdx).append("\">")
          .append("<v>").append(value).append("</v></c>");
    }

    private static String colLetter(int zeroBasedIndex) {
        StringBuilder col = new StringBuilder();
        int idx = zeroBasedIndex;
        while (idx >= 0) {
            col.insert(0, (char) ('A' + (idx % 26)));
            idx = (idx / 26) - 1;
        }
        return col.toString();
    }

    private static String safeStr(String val, String fallback) {
        return (val != null && !val.trim().isEmpty()) ? val : fallback;
    }

    private static String formatStarLabel(int star) {
        switch (star) {
            case 5: return "5 sao - Tuyệt vời";
            case 4: return "4 sao - Tốt";
            case 3: return "3 sao - Bình thường";
            case 2: return "2 sao - Kém";
            case 1: return "1 sao - Rất kém";
            default: return star + " sao";
        }
    }

    private static String escapeXml(String input) {
        if (input == null) return "";
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            // Bỏ qua ký tự điều khiển không hợp lệ trong XML 1.0
            if (ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') {
                continue;
            }
            switch (ch) {
                case '&': out.append("&amp;"); break;
                case '<': out.append("&lt;"); break;
                case '>': out.append("&gt;"); break;
                case '"': out.append("&quot;"); break;
                case '\'': out.append("&apos;"); break;
                default: out.append(ch); break;
            }
        }
        return out.toString();
    }

    private static String buildContentTypesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
            + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
            + "</Types>";
    }

    private static String buildRootRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
            + "</Relationships>";
    }

    private static String buildWorkbookXml(String sheetName) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\""
            + " xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
            + "<sheets><sheet name=\"" + escapeXml(sheetName) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
            + "</workbook>";
    }

    private static String buildWorkbookRelsXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
            + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
            + "</Relationships>";
    }

    private static String buildStylesXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<fonts count=\"2\">"
            +   "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
            +   "<font><b/><sz val=\"11\"/><color rgb=\"FF111111\"/><name val=\"Calibri\"/></font>"
            + "</fonts>"
            + "<fills count=\"4\">"
            +   "<fill><patternFill patternType=\"none\"/></fill>"
            +   "<fill><patternFill patternType=\"gray125\"/></fill>"
            +   "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFD4AF37\"/></patternFill></fill>"
            +   "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFAF8F2\"/></patternFill></fill>"
            + "</fills>"
            + "<borders count=\"2\">"
            +   "<border><left/><right/><top/><bottom/><diagonal/></border>"
            +   "<border>"
            +     "<left style=\"thin\"><color rgb=\"FFD0D0D0\"/></left>"
            +     "<right style=\"thin\"><color rgb=\"FFD0D0D0\"/></right>"
            +     "<top style=\"thin\"><color rgb=\"FFD0D0D0\"/></top>"
            +     "<bottom style=\"thin\"><color rgb=\"FFD0D0D0\"/></bottom>"
            +     "<diagonal/>"
            +   "</border>"
            + "</borders>"
            + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
            + "<cellXfs count=\"6\">"
            // 0: default
            +   "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
            // 1: header (bold, gold fill, border, centered)
            +   "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\">"
            +     "<alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/>"
            +   "</xf>"
            // 2: body text (border, wrap)
            +   "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\">"
            +     "<alignment vertical=\"center\" wrapText=\"1\"/>"
            +   "</xf>"
            // 3: body centered
            +   "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"1\" xfId=\"0\" applyBorder=\"1\" applyAlignment=\"1\">"
            +     "<alignment horizontal=\"center\" vertical=\"center\"/>"
            +   "</xf>"
            // 4: zebra body text
            +   "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\">"
            +     "<alignment vertical=\"center\" wrapText=\"1\"/>"
            +   "</xf>"
            // 5: zebra body centered
            +   "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"3\" borderId=\"1\" xfId=\"0\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\">"
            +     "<alignment horizontal=\"center\" vertical=\"center\"/>"
            +   "</xf>"
            + "</cellXfs>"
            + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
            + "</styleSheet>";
    }
}
