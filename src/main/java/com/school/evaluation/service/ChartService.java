package com.school.evaluation.service;

import com.school.evaluation.model.Dimension;
import com.school.evaluation.model.GrowthComparison;
import lombok.extern.slf4j.Slf4j;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.ValueAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.SpiderWebPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.title.LegendTitle;
import org.jfree.data.category.DefaultCategoryDataset;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ChartService {

    private static final int DEFAULT_WIDTH = 600;
    private static final int DEFAULT_HEIGHT = 400;

    public byte[] generateRadarChart(Map<String, Double> scores, List<Dimension> dimensions, String title) {
        try {
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            String seriesName = "得分";

            for (Dimension dim : dimensions) {
                Double score = scores.get(dim.getCode());
                dataset.addValue(score != null ? score : 0, seriesName, dim.getName());
            }

            SpiderWebPlot plot = new SpiderWebPlot(dataset);
            plot.setMaxValue(100);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlinePaint(Color.LIGHT_GRAY);
            plot.setSeriesPaint(0, new Color(102, 126, 234));
            plot.setInteriorGap(0.3);
            plot.setLabelFont(new Font("SansSerif", Font.PLAIN, 12));

            JFreeChart chart = new JFreeChart(title, JFreeChart.DEFAULT_TITLE_FONT, plot, false);
            chart.setBackgroundPaint(Color.WHITE);

            byte[] imageBytes;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ChartUtils.writeChartAsPNG(baos, chart, DEFAULT_WIDTH, DEFAULT_HEIGHT);
                imageBytes = baos.toByteArray();
            }

            return imageBytes;
        } catch (IOException e) {
            log.error("生成雷达图失败", e);
            return new byte[0];
        }
    }

    public byte[] generateRadarChartThumbnail(Map<String, Double> scores, List<Dimension> dimensions) {
        try {
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            String seriesName = "得分";

            for (Dimension dim : dimensions) {
                Double score = scores.get(dim.getCode());
                dataset.addValue(score != null ? score : 0, seriesName, dim.getName());
            }

            SpiderWebPlot plot = new SpiderWebPlot(dataset);
            plot.setMaxValue(100);
            plot.setBackgroundPaint(Color.WHITE);
            plot.setOutlinePaint(null);
            plot.setSeriesPaint(0, new Color(102, 126, 234));
            plot.setInteriorGap(0.3);
            plot.setLabelFont(new Font("SansSerif", Font.PLAIN, 9));

            JFreeChart chart = new JFreeChart("", JFreeChart.DEFAULT_TITLE_FONT, plot, false);
            chart.setBackgroundPaint(Color.WHITE);
            chart.clearSubtitles();

            byte[] imageBytes;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ChartUtils.writeChartAsPNG(baos, chart, 150, 150);
                imageBytes = baos.toByteArray();
            }

            return imageBytes;
        } catch (IOException e) {
            log.error("生成雷达缩略图失败", e);
            return new byte[0];
        }
    }

    public byte[] generateGrowthBarChart(List<GrowthComparison> comparisons, String title) {
        try {
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();

            for (GrowthComparison gc : comparisons) {
                String name = gc.getDimensionName();
                double prev = gc.getPreviousScore() != null ? gc.getPreviousScore() : 0;
                double curr = gc.getCurrentScore() != null ? gc.getCurrentScore() : 0;
                dataset.addValue(prev, "上学期", name);
                dataset.addValue(curr, "本学期", name);
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    title,
                    "维度",
                    "分数",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true,
                    true,
                    false
            );

            chart.setBackgroundPaint(Color.WHITE);

            CategoryPlot plot = chart.getCategoryPlot();
            plot.setBackgroundPaint(Color.WHITE);
            plot.setRangeGridlinePaint(Color.LIGHT_GRAY);

            ValueAxis rangeAxis = plot.getRangeAxis();
            rangeAxis.setRange(0, 100);

            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, new Color(150, 150, 150));
            renderer.setSeriesPaint(1, new Color(70, 130, 180));
            renderer.setDrawBarOutline(false);

            byte[] imageBytes;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                ChartUtils.writeChartAsPNG(baos, chart, DEFAULT_WIDTH, DEFAULT_HEIGHT);
                imageBytes = baos.toByteArray();
            }

            return imageBytes;
        } catch (IOException e) {
            log.error("生成成长对比图失败", e);
            return new byte[0];
        }
    }

    public BufferedImage generateRadarChartImage(Map<String, Double> scores, List<Dimension> dimensions, String title) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        String seriesName = "得分";

        for (Dimension dim : dimensions) {
            Double score = scores.get(dim.getCode());
            dataset.addValue(score != null ? score : 0, seriesName, dim.getName());
        }

        SpiderWebPlot plot = new SpiderWebPlot(dataset);
        plot.setMaxValue(100);
        plot.setBackgroundPaint(Color.WHITE);
        plot.setSeriesPaint(0, new Color(102, 126, 234));
        plot.setInteriorGap(0.3);
        plot.setLabelFont(new Font("SansSerif", Font.PLAIN, 12));

        JFreeChart chart = new JFreeChart(title, JFreeChart.DEFAULT_TITLE_FONT, plot, true);
        chart.setBackgroundPaint(Color.WHITE);

        return chart.createBufferedImage(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }
}
