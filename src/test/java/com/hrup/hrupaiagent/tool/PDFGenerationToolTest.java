package com.hrup.hrupaiagent.tool;

import com.hrup.hrupaiagent.comment.constant.FileConstant;
import com.hrup.hrupaiagent.storage.ObjectStorageService;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PDFGenerationToolTest {

    @Test
    void generatePDFCreatesReadablePdfFileAndReturnsUrl() throws Exception {
        PDFGenerationTool tool = new PDFGenerationTool(new TestObjectStorageService());
        String fileName = "pdf-tool-test.pdf";

        String result = tool.generatePDF(fileName, "五一小长假健身计划\n练背、练胸、练腿。");

        Path pdfPath = Path.of(FileConstant.FILE_UPLOAD_PATH, "pdf", fileName);
        assertTrue(result.startsWith("PDF generated successfully. URL:"));
        assertTrue(result.contains("http://localhost:8080/api/files/pdf/" + fileName));
        assertTrue(Files.exists(pdfPath));
        assertTrue(Files.size(pdfPath) > 0);
        assertFalse(result.startsWith("Error generating PDF:"));

        try (PdfDocument pdfDocument = new PdfDocument(new PdfReader(pdfPath.toString()))) {
            assertEquals(1, pdfDocument.getNumberOfPages());
        }
    }

    static class TestObjectStorageService implements ObjectStorageService {

        @Override
        public String upload(Path localFile, String objectName) throws IOException {
            assertTrue(Files.exists(localFile));
            return "http://localhost:8080/api/files/" + objectName;
        }
    }
}
