package com.school.evaluation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationResult {
    private Student student;
    private String semester;
    private Map<String, Double> dimensionScores;
    private double weightedScore;
    private String grade;
    private String gradeDescription;
    private String comment;
    private boolean hasAllDimensions;
}
