package com.school.evaluation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GrowthComparison {
    private String dimensionCode;
    private String dimensionName;
    private Double previousScore;
    private Double currentScore;
    private Double difference;
    private boolean improved;
    private boolean significantImprovement;
}
