package PdfCompareTwo.controller;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import PdfCompareTwo.service.PdfCompareService;

@RestController
@RequestMapping("/compare")
public class PdfCompareController {

    private final PdfCompareService pdfCompareService;

    public PdfCompareController(PdfCompareService pdfCompareService) {
        this.pdfCompareService = pdfCompareService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadAndCompare(
            @RequestParam("wordFile") MultipartFile wordFile,
            @RequestParam("dataFile") MultipartFile dataFile) {

        if (wordFile.isEmpty() || dataFile.isEmpty()) {
            return ResponseEntity.badRequest().body("Error: Both files must be provided.");
        }

        if (!"application/pdf".equals(wordFile.getContentType()) ||
            !"application/pdf".equals(dataFile.getContentType())) {
            return ResponseEntity.badRequest().body("Error: Both files must be in PDF format.");
        }

        try {
            Long fileId = pdfCompareService.compareAndSaveExcel(wordFile, dataFile);
            return ResponseEntity.ok("Excel generated and saved successfully. File ID: " + fileId);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("Error processing files: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Unexpected error: " + e.getMessage());
        }
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> downloadExcel(@PathVariable Long id) {
        byte[] fileData = pdfCompareService.getExcelFileById(id);

        if (fileData == null) {
            return ResponseEntity.notFound().build(); // 404
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=ComparisonResult.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(fileData);
    }
}
