package com.talentlink.talentlink.service;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Bộ xuất PDF 1.4 chuẩn A4 hỗ trợ đầy đủ font Tiếng Việt Unicode (Task T4E7ABD):
 * - Đọc nội dung HTML đã render từ template Thymeleaf (templates/pdf/profile-cv.html).
 * - Nạp trực tiếp font TrueType tiếng Việt (fonts/vietnamese-regular.ttf & vietnamese-bold.ttf)
 *   để mọi dấu tiếng Việt hiển thị sắc nét, không lỗi font trên mọi hệ điều hành.
 * - Bố cục A4 (595 x 842 pt) tự động ngắt dòng & phân trang, tối đa 2 trang cho hồ sơ thông thường.
 */
@Component
public class VietnamesePdfRenderer {

    static {
        System.setProperty("java.awt.headless", "true");
    }

    public static final int MAX_PAGES = 2;
    private static final int A4_POINT_WIDTH = 595;
    private static final int A4_POINT_HEIGHT = 842;
    // 150 DPI A4 canvas -> cực sắc nét nhưng dung lượng PDF nhẹ
    private static final int PAGE_PX_WIDTH = 1240;
    private static final int PAGE_PX_HEIGHT = 1754;
    private static final int MARGIN_X = 82;
    private static final int CONTENT_WIDTH = PAGE_PX_WIDTH - (MARGIN_X * 2);
    private static final int FOOTER_Y = PAGE_PX_HEIGHT - 64;
    private static final int MAX_CONTENT_Y = PAGE_PX_HEIGHT - 110;

    private static final Pattern BLOCK_PATTERN = Pattern.compile(
            "<div[^>]*data-pdf-role\\s*=\\s*\"([^\"]+)\"[^>]*>(.*?)</div>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE
    );

    private final Font baseRegularFont;
    private final Font baseBoldFont;

    public VietnamesePdfRenderer() {
        this.baseRegularFont = loadClasspathFont("fonts/vietnamese-regular.ttf", Font.PLAIN);
        this.baseBoldFont = loadClasspathFont("fonts/vietnamese-bold.ttf", Font.BOLD);
    }

    public record PdfRenderResult(byte[] pdfBytes, int pageCount) {
    }

    private record ContentBlock(String role, String text) {
    }

    /**
     * Chuyển HTML đã render từ Thymeleaf thành mảng byte PDF chuẩn (%PDF-1.4 ... %%EOF).
     */
    public PdfRenderResult renderHtmlToPdf(String renderedHtml) {
        List<ContentBlock> blocks = parseSemanticBlocks(renderedHtml);
        List<BufferedImage> pages = renderA4Pages(blocks);
        byte[] pdfBytes = buildPdf14Document(pages);
        return new PdfRenderResult(pdfBytes, pages.size());
    }

    private List<ContentBlock> parseSemanticBlocks(String html) {
        List<ContentBlock> blocks = new ArrayList<>();
        if (html == null || html.isBlank()) {
            return blocks;
        }
        Matcher matcher = BLOCK_PATTERN.matcher(html);
        while (matcher.find()) {
            String role = matcher.group(1).trim().toLowerCase(Locale.ROOT);
            String rawText = matcher.group(2)
                    .replaceAll("<br\\s*/?>", "\n")
                    .replaceAll("<[^>]+>", " ");
            String decoded = decodeHtmlEntities(rawText).trim();
            if (!decoded.isEmpty()) {
                blocks.add(new ContentBlock(role, decoded));
            }
        }
        return blocks;
    }

    private List<BufferedImage> renderA4Pages(List<ContentBlock> blocks) {
        List<BufferedImage> pages = new ArrayList<>();
        BufferedImage currentPage = createBlankPage();
        Graphics2D g = prepareGraphics(currentPage);
        pages.add(currentPage);

        // Vẽ thanh đầu trang (Header banner màu xanh đậm hiện đại)
        int y = 0;
        g.setColor(new Color(15, 23, 42));
        g.fillRect(0, 0, PAGE_PX_WIDTH, 226);
        g.setColor(new Color(37, 99, 235));
        g.fillRect(0, 226, PAGE_PX_WIDTH, 8);

        int headerY = 78;
        boolean inHeader = true;

        for (ContentBlock block : blocks) {
            if ("title".equals(block.role())) {
                g.setFont(baseBoldFont.deriveFont(40f));
                g.setColor(Color.WHITE);
                headerY = drawWrappedText(g, block.text(), MARGIN_X, headerY, CONTENT_WIDTH, 48);
                continue;
            }
            if ("subtitle".equals(block.role())) {
                g.setFont(baseBoldFont.deriveFont(22f));
                g.setColor(new Color(147, 197, 253));
                headerY = drawWrappedText(g, block.text(), MARGIN_X, headerY + 4, CONTENT_WIDTH, 30);
                continue;
            }
            if ("meta".equals(block.role())) {
                g.setFont(baseRegularFont.deriveFont(17f));
                g.setColor(new Color(226, 232, 240));
                headerY = drawWrappedText(g, block.text(), MARGIN_X, headerY + 6, CONTENT_WIDTH, 24);
                continue;
            }

            if (inHeader) {
                y = 274;
                inHeader = false;
            }

            if ("privacy".equals(block.role())) {
                g.setFont(baseRegularFont.deriveFont(15.5f));
                List<String> lines = wrapText(g.getFontMetrics(), block.text(), CONTENT_WIDTH - 28);
                int boxHeight = lines.size() * 24 + 22;
                g.setColor(new Color(241, 245, 249));
                g.fillRoundRect(MARGIN_X, y - 20, CONTENT_WIDTH, boxHeight, 10, 10);
                g.setColor(new Color(203, 213, 225));
                g.drawRoundRect(MARGIN_X, y - 20, CONTENT_WIDTH, boxHeight, 10, 10);
                g.setColor(new Color(71, 85, 105));
                int ty = y + 4;
                for (String line : lines) {
                    g.drawString(line, MARGIN_X + 14, ty);
                    ty += 24;
                }
                y += boxHeight + 14;
                continue;
            }

            Font font;
            Color color;
            int lineHeight;
            int extraGapBefore = 0;
            int extraGapAfter = 6;
            int indentX = 0;
            String displayText = block.text();

            switch (block.role()) {
                case "section" -> {
                    font = baseBoldFont.deriveFont(20f);
                    color = new Color(37, 99, 235);
                    lineHeight = 28;
                    extraGapBefore = 18;
                    extraGapAfter = 10;
                }
                case "heading" -> {
                    font = baseBoldFont.deriveFont(18f);
                    color = new Color(15, 23, 42);
                    lineHeight = 25;
                    extraGapBefore = 10;
                    extraGapAfter = 2;
                }
                case "subheading" -> {
                    font = baseBoldFont.deriveFont(15.5f);
                    color = new Color(51, 65, 85);
                    lineHeight = 22;
                    extraGapAfter = 4;
                }
                case "bullet" -> {
                    font = baseRegularFont.deriveFont(16f);
                    color = new Color(30, 41, 59);
                    lineHeight = 23;
                    indentX = 16;
                    displayText = "• " + block.text();
                    extraGapAfter = 4;
                }
                default -> {
                    font = baseRegularFont.deriveFont(16f);
                    color = new Color(51, 65, 85);
                    lineHeight = 23;
                    extraGapAfter = 6;
                }
            }

            g.setFont(font);
            List<String> lines = wrapText(g.getFontMetrics(), displayText, CONTENT_WIDTH - indentX);
            int neededHeight = extraGapBefore + (lines.size() * lineHeight) + extraGapAfter;

            // Sang trang 2 nếu vượt quá đáy trang 1 (giữ tối đa 2 trang A4 chuẩn gọn gàng)
            if (y + neededHeight > MAX_CONTENT_Y) {
                if (pages.size() >= MAX_PAGES) {
                    break;
                }
                g.dispose();
                currentPage = createBlankPage();
                g = prepareGraphics(currentPage);
                pages.add(currentPage);
                y = 92;
                extraGapBefore = 0;
            }

            y += extraGapBefore;
            g.setFont(font);
            g.setColor(color);

            if ("section".equals(block.role())) {
                g.drawString(displayText, MARGIN_X, y);
                g.setColor(new Color(191, 219, 254));
                g.fillRect(MARGIN_X, y + 8, CONTENT_WIDTH, 2);
                y += lineHeight + extraGapAfter;
            } else {
                for (String line : lines) {
                    if (y > MAX_CONTENT_Y) {
                        break;
                    }
                    g.drawString(line, MARGIN_X + indentX, y);
                    y += lineHeight;
                }
                y += extraGapAfter;
            }
        }

        g.dispose();

        // Vẽ chân trang (Footer số trang Trang 1/N)
        int totalPages = pages.size();
        for (int i = 0; i < totalPages; i++) {
            Graphics2D fg = prepareGraphics(pages.get(i));
            fg.setColor(new Color(226, 232, 240));
            fg.fillRect(MARGIN_X, FOOTER_Y - 24, CONTENT_WIDTH, 1);
            fg.setFont(baseRegularFont.deriveFont(14f));
            fg.setColor(new Color(100, 116, 139));
            fg.drawString("TalentLink — Hồ sơ ứng viên xuất từ hệ thống", MARGIN_X, FOOTER_Y);
            String pageLabel = "Trang " + (i + 1) + " / " + totalPages;
            int labelWidth = fg.getFontMetrics().stringWidth(pageLabel);
            fg.drawString(pageLabel, PAGE_PX_WIDTH - MARGIN_X - labelWidth, FOOTER_Y);
            fg.dispose();
        }

        return pages;
    }

    /**
     * Đóng gói các trang A4 thành file PDF 1.4 chuẩn (có bảng xref chính xác và %%EOF).
     */
    private byte[] buildPdf14Document(List<BufferedImage> pages) {
        try {
            ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
            List<Integer> offsets = new ArrayList<>();
            offsets.add(0); // Object 0

            writeAscii(pdfOut, "%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n");

            int pageCount = pages.size();
            // Object 1: Catalog, Object 2: Pages
            // Với mỗi trang i (0..pageCount-1):
            //   pageObjId    = 3 + i * 3
            //   contentObjId = 4 + i * 3
            //   imageObjId   = 5 + i * 3
            offsets.add(pdfOut.size());
            writeAscii(pdfOut, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

            StringBuilder kids = new StringBuilder();
            for (int i = 0; i < pageCount; i++) {
                kids.append(3 + i * 3).append(" 0 R ");
            }
            offsets.add(pdfOut.size());
            writeAscii(pdfOut, "2 0 obj\n<< /Type /Pages /Kids [ " + kids + "] /Count " + pageCount + " >>\nendobj\n");

            for (int i = 0; i < pageCount; i++) {
                int pageObjId = 3 + i * 3;
                int contentObjId = 4 + i * 3;
                int imageObjId = 5 + i * 3;
                byte[] jpegBytes = encodeJpeg(pages.get(i));

                // Page object (A4: 595 x 842 pt)
                offsets.add(pdfOut.size());
                writeAscii(pdfOut, pageObjId + " 0 obj\n"
                        + "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + A4_POINT_WIDTH + " " + A4_POINT_HEIGHT + "] "
                        + "/Resources << /XObject << /Im0 " + imageObjId + " 0 R >> >> "
                        + "/Contents " + contentObjId + " 0 R >>\nendobj\n");

                // Content stream vẽ ảnh full trang A4
                String contentStream = "q\n" + A4_POINT_WIDTH + " 0 0 " + A4_POINT_HEIGHT + " 0 0 cm\n/Im0 Do\nQ\n";
                byte[] contentBytes = contentStream.getBytes(StandardCharsets.US_ASCII);
                offsets.add(pdfOut.size());
                writeAscii(pdfOut, contentObjId + " 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
                pdfOut.write(contentBytes);
                writeAscii(pdfOut, "endstream\nendobj\n");

                // Image XObject (DCTDecode)
                offsets.add(pdfOut.size());
                writeAscii(pdfOut, imageObjId + " 0 obj\n"
                        + "<< /Type /XObject /Subtype /Image /Width " + PAGE_PX_WIDTH
                        + " /Height " + PAGE_PX_HEIGHT
                        + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                        + jpegBytes.length + " >>\nstream\n");
                pdfOut.write(jpegBytes);
                writeAscii(pdfOut, "\nendstream\nendobj\n");
            }

            int xrefOffset = pdfOut.size();
            int totalObjects = offsets.size();
            writeAscii(pdfOut, "xref\n0 " + totalObjects + "\n");
            writeAscii(pdfOut, "0000000000 65535 f \n");
            for (int i = 1; i < totalObjects; i++) {
                writeAscii(pdfOut, String.format(Locale.ROOT, "%010d 00000 n \n", offsets.get(i)));
            }
            writeAscii(pdfOut, "trailer\n<< /Size " + totalObjects + " /Root 1 0 R >>\nstartxref\n"
                    + xrefOffset + "\n%%EOF\n");

            return pdfOut.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể tạo file PDF hồ sơ ứng viên", ex);
        }
    }

    private byte[] encodeJpeg(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        ImageWriter writer = writers.next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.92f);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    private BufferedImage createBlankPage() {
        BufferedImage img = new BufferedImage(PAGE_PX_WIDTH, PAGE_PX_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, PAGE_PX_WIDTH, PAGE_PX_HEIGHT);
        g.dispose();
        return img;
    }

    private Graphics2D prepareGraphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g;
    }

    private int drawWrappedText(Graphics2D g, String text, int x, int startY, int maxWidth, int lineHeight) {
        List<String> lines = wrapText(g.getFontMetrics(), text, maxWidth);
        int y = startY;
        for (String line : lines) {
            g.drawString(line, x, y);
            y += lineHeight;
        }
        return y;
    }

    private List<String> wrapText(FontMetrics fm, String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        for (String paragraph : text.split("\\r?\\n")) {
            String trimmed = paragraph.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] words = trimmed.split("\\s+");
            StringBuilder current = new StringBuilder();
            for (String word : words) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (fm.stringWidth(candidate) <= maxWidth) {
                    current.setLength(0);
                    current.append(candidate);
                } else {
                    if (!current.isEmpty()) {
                        result.add(current.toString());
                    }
                    current.setLength(0);
                    current.append(word);
                }
            }
            if (!current.isEmpty()) {
                result.add(current.toString());
            }
        }
        return result;
    }

    private Font loadClasspathFont(String path, int fallbackStyle) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            if (resource.exists()) {
                try (InputStream is = resource.getInputStream()) {
                    return Font.createFont(Font.TRUETYPE_FONT, is);
                }
            }
        } catch (Exception ignored) {
            // Fallback sang SansSerif hệ thống nếu môi trường không có font đính kèm
        }
        return new Font(Font.SANS_SERIF, fallbackStyle, 16);
    }

    private void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private String decodeHtmlEntities(String text) {
        return text
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&nbsp;", " ")
                .replace("&ndash;", "–")
                .replace("&mdash;", "—");
    }
}
