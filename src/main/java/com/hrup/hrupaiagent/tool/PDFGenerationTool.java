package com.hrup.hrupaiagent.tool;

import cn.hutool.core.io.FileUtil;
import com.hrup.hrupaiagent.comment.constant.FileConstant;
import com.hrup.hrupaiagent.storage.ObjectStorageService;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFontFactory.EmbeddingStrategy;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * PDF generation tool.
 */
public class PDFGenerationTool {

    private final ObjectStorageService objectStorageService;

    public PDFGenerationTool(ObjectStorageService objectStorageService) {
        this.objectStorageService = objectStorageService;
    }

    @Tool(description = "Generate a PDF file with given content and return the accessible PDF URL", returnDirect = true)
    public String generatePDF(
            @ToolParam(description = "Name of the file to save the generated PDF") String fileName,
            @ToolParam(description = "Content to be included in the PDF") String content) {
        String safeFileName = normalizePdfFileName(fileName);
        String fileDir = FileConstant.FILE_UPLOAD_PATH + "/pdf";
        String filePath = fileDir + "/" + safeFileName;
        try {
            FileUtil.mkdir(fileDir);

            try (PdfWriter writer = new PdfWriter(filePath);
                 PdfDocument pdf = new PdfDocument(writer);
                 Document document = new Document(pdf)) {

                document.setFont(createChineseFont());
                document.add(new Paragraph(content));
            }

            String fileUrl = objectStorageService.upload(Path.of(filePath), "pdf/" + safeFileName);
            return "PDF generated successfully. URL: " + fileUrl;
        } catch (IOException e) {
            return "Error generating PDF: " + e.getMessage();
        }
    }

    private String normalizePdfFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be blank");
        }
        String safeFileName = Path.of(fileName).getFileName().toString();
        if (!safeFileName.toLowerCase().endsWith(".pdf")) {
            safeFileName = safeFileName + ".pdf";
        }
        return safeFileName;
    }

    private PdfFont createChineseFont() throws IOException {
        Path fontPath = Paths.get("C:/Windows/Fonts/simhei.ttf");
        if (!Files.exists(fontPath)) {
            fontPath = Paths.get("C:/Windows/Fonts/simsun.ttc");
        }
        if (!Files.exists(fontPath)) {
            fontPath = Paths.get("C:/Windows/Fonts/STSONG.TTF");
        }

        if (Files.exists(fontPath)) {
            return PdfFontFactory.createFont(
                    fontPath.toString(),
                    PdfEncodings.IDENTITY_H,
                    EmbeddingStrategy.FORCE_EMBEDDED
            );
        }

        return PdfFontFactory.createFont("STSongStd-Light", "UniGB-UCS2-H");
    }
}
