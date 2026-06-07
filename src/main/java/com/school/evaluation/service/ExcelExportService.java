package com.school.evaluation.service;

import com.school.evaluation.model.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Slf4j
@Service
public class ExcelExportService {
    private final EvaluationService evaluationService;

    public ExcelExportService(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    public byte[] exportClassEvaluationExcel(String classId, String semester) {
        List<EvaluationResult> results = evaluationService.getClassEvaluationResults(classId, semester);
        List<Dimension> dimensions = evaluationService.getDimensions();
        ClassInfo classInfo = evaluationService.getClassById(classId);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("班级评价数据");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            int rowNum = 0;
            Row headerRow = sheet.createRow(rowNum++);
            int colNum = 0;

            createCell(headerRow, colNum++, "学号", headerStyle);
            createCell(headerRow, colNum++, "姓名", headerStyle);
            createCell(headerRow, colNum++, "性别", headerStyle);

            for (Dimension dim : dimensions) {
                createCell(headerRow, colNum++, dim.getName(), headerStyle);
            }

            createCell(headerRow, colNum++, "综合分", headerStyle);
            createCell(headerRow, colNum++, "等级", headerStyle);
            createCell(headerRow, colNum++, "评语", headerStyle);

            for (EvaluationResult result : results) {
                Row row = sheet.createRow(rowNum++);
                colNum = 0;
                Student student = result.getStudent();

                createCell(row, colNum++, student.getStudentId(), dataStyle);
                createCell(row, colNum++, student.getName(), dataStyle);
                createCell(row, colNum++, student.getGender(), dataStyle);

                for (Dimension dim : dimensions) {
                    Double score = result.getDimensionScores().get(dim.getCode());
                    String scoreStr = (score != null) ? String.format("%.1f", score) : "";
                    createCell(row, colNum++, scoreStr, dataStyle);
                }

                createCell(row, colNum++, String.format("%.2f", result.getWeightedScore()), dataStyle);
                createCell(row, colNum++, result.getGrade(), dataStyle);
                createCell(row, colNum++, result.getComment() != null ? result.getComment() : "", dataStyle);
            }

            for (int i = 0; i < 10; i++) {
                sheet.autoSizeColumn(i);
            }

            Sheet dimSheet = workbook.createSheet("维度权重说明");
            Row dimHeader = dimSheet.createRow(0);
            createCell(dimHeader, 0, "维度", headerStyle);
            createCell(dimHeader, 1, "权重", headerStyle);
            createCell(dimHeader, 2, "满分", headerStyle);

            for (int i = 0; i < dimensions.size(); i++) {
                Dimension dim = dimensions.get(i);
                Row row = dimSheet.createRow(i + 1);
                createCell(row, 0, dim.getName(), dataStyle);
                createCell(row, 1, String.format("%.0f%%", dim.getWeight() * 100), dataStyle);
                createCell(row, 2, String.valueOf(dim.getMaxScore()), dataStyle);
            }

            dimSheet.autoSizeColumn(0);
            dimSheet.autoSizeColumn(1);
            dimSheet.autoSizeColumn(2);

            Sheet gradeSheet = workbook.createSheet("等级规则");
            Row gradeHeader = gradeSheet.createRow(0);
            createCell(gradeHeader, 0, "等级", headerStyle);
            createCell(gradeHeader, 1, "说明", headerStyle);
            createCell(gradeHeader, 2, "最低分", headerStyle);
            createCell(gradeHeader, 3, "最高分", headerStyle);

            List<GradeRule> gradeRules = evaluationService.getGradeRules();
            for (int i = 0; i < gradeRules.size(); i++) {
                GradeRule rule = gradeRules.get(i);
                Row row = gradeSheet.createRow(i + 1);
                createCell(row, 0, rule.getGrade(), dataStyle);
                createCell(row, 1, rule.getDescription(), dataStyle);
                createCell(row, 2, String.valueOf(rule.getMinScore()), dataStyle);
                createCell(row, 3, String.valueOf(rule.getMaxScore()), dataStyle);
            }

            gradeSheet.autoSizeColumn(0);
            gradeSheet.autoSizeColumn(1);
            gradeSheet.autoSizeColumn(2);
            gradeSheet.autoSizeColumn(3);

            workbook.write(baos);
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("导出Excel失败", e);
            return new byte[0];
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private void createCell(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }
}
