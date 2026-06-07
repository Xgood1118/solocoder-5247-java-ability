package com.school.evaluation.repository;

import com.school.evaluation.model.*;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
@Component
public class DataStore {
    private List<Dimension> dimensions = new ArrayList<>();
    private List<GradeRule> gradeRules = new ArrayList<>();
    private Map<String, ClassInfo> classes = new ConcurrentHashMap<>();
    private Map<String, Student> students = new ConcurrentHashMap<>();
    private Map<String, EvaluationRecord> evaluationRecords = new ConcurrentHashMap<>();
    private Map<String, TokenMapping> tokenMappings = new ConcurrentHashMap<>();
    private String currentSemester;
    private String previousSemester;
}
