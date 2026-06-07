package com.school.evaluation.controller;

import com.school.evaluation.model.*;
import com.school.evaluation.service.ChartService;
import com.school.evaluation.service.EvaluationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EvaluationController {
    private final EvaluationService evaluationService;
    private final ChartService chartService;

    public EvaluationController(EvaluationService evaluationService, ChartService chartService) {
        this.evaluationService = evaluationService;
        this.chartService = chartService;
    }

    @GetMapping("/dimensions")
    public List<Dimension> getDimensions() {
        return evaluationService.getDimensions();
    }

    @GetMapping("/grade-rules")
    public List<GradeRule> getGradeRules() {
        return evaluationService.getGradeRules();
    }

    @GetMapping("/classes")
    public List<ClassInfo> getClasses() {
        return evaluationService.getAllClasses();
    }

    @GetMapping("/classes/{classId}")
    public ClassInfo getClassById(@PathVariable String classId) {
        return evaluationService.getClassById(classId);
    }

    @GetMapping("/classes/{classId}/students")
    public List<Student> getStudentsByClass(@PathVariable String classId) {
        return evaluationService.getStudentsByClass(classId);
    }

    @GetMapping("/students/{studentId}")
    public Student getStudentById(@PathVariable String studentId) {
        return evaluationService.getStudentById(studentId);
    }

    @GetMapping("/evaluation/{studentId}")
    public EvaluationResult getEvaluation(@PathVariable String studentId,
                                          @RequestParam(required = false) String semester) {
        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }
        return evaluationService.getEvaluationResult(studentId, semester);
    }

    @GetMapping("/evaluation/class/{classId}")
    public List<EvaluationResult> getClassEvaluations(@PathVariable String classId,
                                                       @RequestParam(required = false) String semester) {
        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }
        return evaluationService.getClassEvaluationResults(classId, semester);
    }

    @GetMapping("/growth/{studentId}")
    public List<GrowthComparison> getGrowthComparison(@PathVariable String studentId) {
        return evaluationService.getGrowthComparison(studentId);
    }

    @PostMapping("/evaluation/{studentId}")
    public ResponseEntity<Map<String, Object>> updateEvaluation(
            @PathVariable String studentId,
            @RequestParam(required = false) String semester,
            @RequestBody Map<String, Object> body) {

        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> rawScores = (Map<String, Object>) body.get("scores");
        Map<String, Double> scores = toDoubleMap(rawScores);
        String comment = (String) body.get("comment");

        try {
            boolean success = evaluationService.updateScores(studentId, semester, scores, comment);
            Map<String, Object> result = new HashMap<>();
            result.put("success", success);
            result.put("message", success ? "保存成功" : "保存失败");
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    @PostMapping("/evaluation/{studentId}/dimension/{dimensionCode}")
    public ResponseEntity<Map<String, Object>> updateSingleDimension(
            @PathVariable String studentId,
            @PathVariable String dimensionCode,
            @RequestParam(required = false) String semester,
            @RequestBody Map<String, Object> body) {

        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }

        Double score = body.get("score") != null ? ((Number) body.get("score")).doubleValue() : null;

        try {
            boolean success = evaluationService.updateSingleDimension(studentId, semester, dimensionCode, score);
            Map<String, Object> result = new HashMap<>();
            result.put("success", success);
            result.put("message", success ? "保存成功" : "保存失败");
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    @PostMapping("/evaluation/class/{classId}/batch")
    public ResponseEntity<Map<String, Object>> batchUpdateClass(
            @PathVariable String classId,
            @RequestParam(required = false) String semester,
            @RequestBody Map<String, Object> body) {

        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }

        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> rawStudentScores = (Map<String, Map<String, Object>>) body.get("studentScores");
        Map<String, Map<String, Double>> studentScores = new HashMap<>();
        if (rawStudentScores != null) {
            for (Map.Entry<String, Map<String, Object>> entry : rawStudentScores.entrySet()) {
                studentScores.put(entry.getKey(), toDoubleMap(entry.getValue()));
            }
        }

        evaluationService.batchUpdateClass(classId, semester, studentScores);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "批量保存成功");
        return ResponseEntity.ok(result);
    }

    @GetMapping(value = "/chart/radar/{studentId}", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] getRadarChart(@PathVariable String studentId,
                                @RequestParam(required = false) String semester) {
        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }
        EvaluationResult result = evaluationService.getEvaluationResult(studentId, semester);
        if (result == null) {
            return new byte[0];
        }
        return chartService.generateRadarChart(result.getDimensionScores(),
                evaluationService.getDimensions(), result.getStudent().getName() + " - 雷达图");
    }

    @GetMapping(value = "/chart/radar-thumbnail/{studentId}", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] getRadarChartThumbnail(@PathVariable String studentId,
                                          @RequestParam(required = false) String semester) {
        if (semester == null || semester.isEmpty()) {
            semester = evaluationService.getCurrentSemester();
        }
        EvaluationResult result = evaluationService.getEvaluationResult(studentId, semester);
        if (result == null) {
            return new byte[0];
        }
        return chartService.generateRadarChartThumbnail(result.getDimensionScores(),
                evaluationService.getDimensions());
    }

    @GetMapping(value = "/chart/growth/{studentId}", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] getGrowthChart(@PathVariable String studentId) {
        List<GrowthComparison> comparisons = evaluationService.getGrowthComparison(studentId);
        Student student = evaluationService.getStudentById(studentId);
        String title = (student != null ? student.getName() : "") + " - 成长对比";
        return chartService.generateGrowthBarChart(comparisons, title);
    }

    @GetMapping("/semesters")
    public Map<String, String> getSemesters() {
        Map<String, String> semesters = new HashMap<>();
        semesters.put("current", evaluationService.getCurrentSemester());
        semesters.put("previous", evaluationService.getPreviousSemester());
        return semesters;
    }

    @GetMapping("/token/{token}")
    public TokenMapping resolveToken(@PathVariable String token) {
        return evaluationService.resolveToken(token);
    }

    private Map<String, Double> toDoubleMap(Map<String, Object> rawMap) {
        Map<String, Double> result = new HashMap<>();
        if (rawMap == null) {
            return result;
        }
        for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
            Object val = entry.getValue();
            if (val instanceof Number) {
                result.put(entry.getKey(), ((Number) val).doubleValue());
            } else if (val == null) {
                result.put(entry.getKey(), null);
            }
        }
        return result;
    }
}
