package com.school.evaluation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GradeRule {
    private String grade;
    private String description;
    private double minScore;
    private double maxScore;
}
