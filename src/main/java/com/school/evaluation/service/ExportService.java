package com.school.evaluation.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.school.evaluation.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ExportService {
    private final EvaluationService evaluationService;
    private final ChartService chartService;

    public ExportService(EvaluationService evaluationService, ChartService chartService) {
        this.evaluationService = evaluationService;
        this.chartService = chartService;
    }

    public byte[] exportStudentReportPdf(String studentId, String semester) {
        EvaluationResult result = evaluationService.getEvaluationResult(studentId, semester);
        if (result == null) {
            return new byte[0];
        }

        Student student = result.getStudent();
        List<Dimension> dimensions = evaluationService.getDimensions();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD);
            Font headingFont = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD);
            Font normalFont = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL);
            Font smallFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);

            Paragraph schoolTitle = new Paragraph("XX中学学生综合素质评价报告", titleFont);
            schoolTitle.setAlignment(Element.ALIGN_CENTER);
            document.add(schoolTitle);
            document.add(Chunk.NEWLINE);

            Paragraph semesterPara = new Paragraph("学期：" + semester, normalFont);
            semesterPara.setAlignment(Element.ALIGN_CENTER);
            document.add(semesterPara);
            document.add(Chunk.NEWLINE);

            PdfPTable infoTable = new PdfPTable(4);
            infoTable.setWidthPercentage(100);
            addInfoCell(infoTable, "学号", student.getStudentId(), normalFont);
            addInfoCell(infoTable, "姓名", student.getName(), normalFont);
            addInfoCell(infoTable, "性别", student.getGender(), normalFont);
            addInfoCell(infoTable, "班级", student.getClassName(), normalFont);
            document.add(infoTable);
            document.add(Chunk.NEWLINE);

            Paragraph radarTitle = new Paragraph("六维能力雷达图", headingFont);
            document.add(radarTitle);
            document.add(Chunk.NEWLINE);

            BufferedImage radarImage = chartService.generateRadarChartImage(
                    result.getDimensionScores(), dimensions, "");
            Image img = Image.getInstance(toByteArray(radarImage));
            img.scaleToFit(400, 300);
            img.setAlignment(Element.ALIGN_CENTER);
            document.add(img);
            document.add(Chunk.NEWLINE);

            Paragraph scoresTitle = new Paragraph("各维度得分明细", headingFont);
            document.add(scoresTitle);
            document.add(Chunk.NEWLINE);

            PdfPTable scoreTable = new PdfPTable(4);
            scoreTable.setWidthPercentage(100);
            addTableHeader(scoreTable, "维度", normalFont);
            addTableHeader(scoreTable, "权重", normalFont);
            addTableHeader(scoreTable, "得分", normalFont);
            addTableHeader(scoreTable, "加权分", normalFont);

            for (Dimension dim : dimensions) {
                Double score = result.getDimensionScores().get(dim.getCode());
                String scoreStr = (score != null) ? String.format("%.1f", score) : "暂无数据";
                double weighted = (score != null) ? score * dim.getWeight() : 0;
                addTableCell(scoreTable, dim.getName(), normalFont);
                addTableCell(scoreTable, String.format("%.0f%%", dim.getWeight() * 100), normalFont);
                addTableCell(scoreTable, scoreStr, normalFont);
                addTableCell(scoreTable, String.format("%.2f", weighted), normalFont);
            }
            document.add(scoreTable);
            document.add(Chunk.NEWLINE);

            Paragraph summaryTitle = new Paragraph("综合评价", headingFont);
            document.add(summaryTitle);
            document.add(Chunk.NEWLINE);

            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(50);
            addInfoCell(summaryTable, "综合分", String.format("%.2f", result.getWeightedScore()), normalFont);
            addInfoCell(summaryTable, "等级", result.getGrade() + " - " + result.getGradeDescription(), normalFont);
            document.add(summaryTable);
            document.add(Chunk.NEWLINE);

            Paragraph commentTitle = new Paragraph("班主任评语", headingFont);
            document.add(commentTitle);
            document.add(Chunk.NEWLINE);

            Paragraph commentContent = new Paragraph(result.getComment() != null ? result.getComment() : "", normalFont);
            commentContent.setLeading(20);
            document.add(commentContent);

            PdfPTable signatureTable = new PdfPTable(2);
            signatureTable.setWidthPercentage(100);
            signatureTable.setSpacingBefore(50);
            addTableCell(signatureTable, "班主任签字：_______________", smallFont);
            addTableCell(signatureTable, "日期：_______________", smallFont);
            document.add(signatureTable);

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("导出PDF失败", e);
            return new byte[0];
        }
    }

    private byte[] toByteArray(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font font) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, font));
        labelCell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        labelCell.setPadding(5);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, font));
        valueCell.setPadding(5);
        table.addCell(valueCell);
    }

    private void addTableHeader(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(5);
        table.addCell(cell);
    }
}
