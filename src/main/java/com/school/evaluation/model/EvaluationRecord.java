package com.school.evaluation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationRecord {
    private String recordId;
    private String studentId;
    private String semester;
    private Map<String, Double> dimensionScores = new HashMap<>();
    private String comment;
    private LocalDateTime updatedAt;
    private Long version;

    public Double getScore(String dimensionCode) {
        return dimensionScores.get(dimensionCode);
    }

    public void setScore(String dimensionCode, Double score) {
        dimensionScores.put(dimensionCode, score);
    }
}
