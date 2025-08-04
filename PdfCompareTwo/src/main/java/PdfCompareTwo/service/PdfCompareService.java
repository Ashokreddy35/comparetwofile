package PdfCompareTwo.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import PdfCompareTwo.model.ExcelFile;
import PdfCompareTwo.repository.ExcelFileRepository;

@Service
public class PdfCompareService {

    @Autowired
    private ExcelFileRepository excelFileRepository;

    public PdfCompareService(ExcelFileRepository excelFileRepository) {
        this.excelFileRepository = excelFileRepository;
    }

    public Long compareAndSaveExcel(MultipartFile wordPdf, MultipartFile dataPdf) throws IOException {
        List<String> wordList = extractWordsFromPdf(wordPdf);
        String dataText = extractTextFromPdf(dataPdf).toLowerCase();

        List<List<String>> resultData = new ArrayList<>();

        for (String word : wordList) {
            String wordLower = word.toLowerCase();
            boolean present = dataText.contains(wordLower);
            int count = countOccurrences(dataText, wordLower);

            resultData.add(Arrays.asList(word, present ? "Yes" : "No", String.valueOf(count)));
        }

        byte[] excelBytes = createExcel(resultData);

        ExcelFile excelFile = new ExcelFile();
        excelFile.setFileName("comparison_result.xlsx");
        excelFile.setFileData(excelBytes);

        ExcelFile saved = excelFileRepository.save(excelFile);
        return saved.getId();  // Return the saved file ID
    }

    public byte[] getExcelFileById(Long id) {
        return excelFileRepository.findById(id)
                .map(ExcelFile::getFileData)
                .orElse(null);
    }

    private List<String> extractWordsFromPdf(MultipartFile file) throws IOException {
        try (PDDocument document = PDDocument.load(file.getInputStream())) {
            String text = new PDFTextStripper().getText(document);
            return Arrays.asList(text.split("\\s+"));
        }
    }

    private String extractTextFromPdf(MultipartFile file) throws IOException {
        try (PDDocument document = PDDocument.load(file.getInputStream())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private int countOccurrences(String data, String word) {
        return data.split("\\b" + Pattern.quote(word) + "\\b", -1).length - 1;
    }

    private byte[] createExcel(List<List<String>> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Comparison");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Word");
            header.createCell(1).setCellValue("Present");
            header.createCell(2).setCellValue("Count");

            int rowNum = 1;
            for (List<String> row : data) {
                Row excelRow = sheet.createRow(rowNum++);
                for (int i = 0; i < row.size(); i++) {
                    excelRow.createCell(i).setCellValue(row.get(i));
                }
            }

            workbook.write(bos);
            return bos.toByteArray();
        }
    }
}
