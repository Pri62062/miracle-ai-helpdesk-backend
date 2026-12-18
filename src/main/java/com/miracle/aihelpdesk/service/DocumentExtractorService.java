
package com.miracle.aihelpdesk.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentExtractorService {

    public String extractText(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded file is empty."
            );
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null) {
            throw new IllegalArgumentException(
                    "File name is missing."
            );
        }

        String extension = getFileExtension(fileName);

        try {

            switch (extension) {

                case "pdf":
                    return extractPdfText(file);

                case "xlsx":
                case "xls":
                    return extractExcelText(file);

                default:
                    throw new IllegalArgumentException(
                            "Unsupported document format: " + extension
                    );
            }

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to read the uploaded document: " + fileName,
                    e
            );
        }
    }

    private String extractPdfText(MultipartFile file)
            throws IOException {

        byte[] fileBytes = file.getBytes();

        try (PDDocument document = Loader.loadPDF(fileBytes)) {

            PDFTextStripper pdfStripper = new PDFTextStripper();

            String extractedText = pdfStripper.getText(document);

            if (extractedText == null || extractedText.isBlank()) {
                return "No readable text found in this PDF.";
            }

            return extractedText;
        }
    }

    private String extractExcelText(MultipartFile file)
            throws IOException {

        StringBuilder result = new StringBuilder();

        DataFormatter formatter = new DataFormatter();

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook =
                     WorkbookFactory.create(inputStream)) {

            for (int sheetIndex = 0;
                    sheetIndex < workbook.getNumberOfSheets();
                    sheetIndex++) {

                Sheet sheet = workbook.getSheetAt(sheetIndex);

                result.append("\nSheet: ")
                      .append(sheet.getSheetName())
                      .append("\n");

                for (Row row : sheet) {

                    for (int cellIndex = 0;
                            cellIndex < row.getLastCellNum();
                            cellIndex++) {

                        String cellValue = "";

                        if (row.getCell(cellIndex) != null) {
                            cellValue = formatter.formatCellValue(
                                    row.getCell(cellIndex)
                            );
                        }

                        result.append(cellValue).append("\t");
                    }

                    result.append("\n");
                }
            }
        }

        if (result.isEmpty()) {
            return "No readable data found in this Excel file.";
        }

        return result.toString();
    }

    private String getFileExtension(String fileName) {

        int lastDot = fileName.lastIndexOf('.');

        if (lastDot == -1 || lastDot == fileName.length() - 1) {
            throw new IllegalArgumentException(
                    "File must have a valid extension."
            );
        }

        return fileName.substring(lastDot + 1)
                       .toLowerCase(Locale.ROOT);
    }
}
