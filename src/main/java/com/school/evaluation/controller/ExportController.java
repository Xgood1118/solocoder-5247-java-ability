package com.school.evaluation.controller;

import com.school.evaluation.service.ExcelExportService;
import com.school.evaluation.service.ExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/export")
public class ExportController {
    private final ExportService exportService;
    private final ExcelExportService excelExportService;

    public ExportController(ExportService exportService, ExcelExportService excelExportService) {
        this.exportService = exportService;
        this.excelExportService = excelExportService;
    }

    @GetMapping("/student/{studentId}/pdf")
    public ResponseEntity<byte[]> exportStudentPdf(@PathVariable String studentId,
                                                    @RequestParam(required = false) String semester) {
        byte[] pdfData = exportService.exportStudentReportPdf(studentId, semester);

        String filename = "学生综合素质评价报告_" + studentId + ".pdf";
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfData);
    }

    @GetMapping("/class/{classId}/excel")
    public ResponseEntity<byte[]> exportClassExcel(@PathVariable String classId,
                                                    @RequestParam(required = false) String semester) {
        byte[] excelData = excelExportService.exportClassEvaluationExcel(classId, semester);

        String filename = "班级评价数据_" + classId + ".xlsx";
        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelData);
    }
}
