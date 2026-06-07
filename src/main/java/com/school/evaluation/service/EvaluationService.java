package com.school.evaluation.service;

import com.school.evaluation.model.*;
import com.school.evaluation.repository.JsonDataRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EvaluationService {
    private final JsonDataRepository repository;
    private final Map<String, ReentrantLock> studentLocks = new ConcurrentHashMap<>();

    public EvaluationService(JsonDataRepository repository) {
        this.repository = repository;
    }

    public EvaluationResult getEvaluationResult(String studentId, String semester) {
        Student student = repository.getStudentById(studentId);
        if (student == null) {
            return null;
        }

        EvaluationRecord record = repository.getEvaluationRecord(studentId, semester);
        Map<String, Double> scores = new LinkedHashMap<>();
        if (record != null && record.getDimensionScores() != null) {
            scores.putAll(record.getDimensionScores());
        }

        double weightedScore = calculateWeightedScore(scores);
        GradeRule grade = calculateGrade(weightedScore, scores);

        EvaluationResult result = new EvaluationResult();
        result.setStudent(student);
        result.setSemester(semester);
        result.setDimensionScores(scores);
        result.setWeightedScore(Math.round(weightedScore * 100.0) / 100.0);
        result.setHasAllDimensions(hasAllDimensions(scores));
        result.setComment(record != null ? record.getComment() : "");

        if (grade != null) {
            result.setGrade(grade.getGrade());
            result.setGradeDescription(grade.getDescription());
        } else {
            result.setGrade("暂无");
            result.setGradeDescription("暂无数据");
        }

        return result;
    }

    private double calculateWeightedScore(Map<String, Double> scores) {
        List<Dimension> dimensions = repository.getDimensions();
        if (dimensions.isEmpty()) {
            return 0.0;
        }

        double totalWeight = 0.0;
        double weightedSum = 0.0;

        for (Dimension dim : dimensions) {
            Double score = scores.get(dim.getCode());
            if (score != null) {
                weightedSum += score * dim.getWeight();
                totalWeight += dim.getWeight();
            }
        }

        if (totalWeight == 0) {
            return 0.0;
        }

        return weightedSum / totalWeight;
    }

    private GradeRule calculateGrade(double weightedScore, Map<String, Double> scores) {
        if (scores == null || scores.isEmpty()) {
            return null;
        }
        boolean hasAnyScore = scores.values().stream().anyMatch(Objects::nonNull);
        if (!hasAnyScore) {
            return null;
        }

        List<GradeRule> rules = repository.getGradeRules();
        for (GradeRule rule : rules) {
            if (weightedScore >= rule.getMinScore() && weightedScore <= rule.getMaxScore()) {
                return rule;
            }
        }
        return null;
    }

    private boolean hasAllDimensions(Map<String, Double> scores) {
        List<Dimension> dimensions = repository.getDimensions();
        if (dimensions.isEmpty()) return true;
        for (Dimension dim : dimensions) {
            if (scores.get(dim.getCode()) == null) {
                return false;
            }
        }
        return true;
    }

    public List<GrowthComparison> getGrowthComparison(String studentId) {
        String currentSemester = repository.getCurrentSemester();
        String previousSemester = repository.getPreviousSemester();

        EvaluationRecord current = repository.getEvaluationRecord(studentId, currentSemester);
        EvaluationRecord previous = repository.getEvaluationRecord(studentId, previousSemester);

        List<Dimension> dimensions = repository.getDimensions();
        List<GrowthComparison> comparisons = new ArrayList<>();

        for (Dimension dim : dimensions) {
            GrowthComparison gc = new GrowthComparison();
            gc.setDimensionCode(dim.getCode());
            gc.setDimensionName(dim.getName());

            Double curScore = (current != null) ? current.getScore(dim.getCode()) : null;
            Double prevScore = (previous != null) ? previous.getScore(dim.getCode()) : null;

            gc.setCurrentScore(curScore);
            gc.setPreviousScore(prevScore);

            if (curScore != null && prevScore != null) {
                double diff = curScore - prevScore;
                gc.setDifference(Math.round(diff * 100.0) / 100.0);
                gc.setImproved(diff >= 0);
                gc.setSignificantImprovement(diff >= 5);
            }

            comparisons.add(gc);
        }

        return comparisons;
    }

    public boolean updateScores(String studentId, String semester, Map<String, Double> scores, String comment) {
        ReentrantLock lock = studentLocks.computeIfAbsent(studentId, k -> new ReentrantLock());
        lock.lock();
        try {
            EvaluationRecord record = repository.getEvaluationRecord(studentId, semester);
            if (record == null) {
                record = new EvaluationRecord();
                record.setRecordId(studentId + "_" + semester);
                record.setStudentId(studentId);
                record.setSemester(semester);
                record.setDimensionScores(new HashMap<>());
                record.setVersion(0L);
            }

            if (scores != null) {
                for (Map.Entry<String, Double> entry : scores.entrySet()) {
                    if (entry.getValue() != null) {
                        if (entry.getValue() < 0 || entry.getValue() > 100) {
                            throw new IllegalArgumentException("分数必须在 0-100 之间: " + entry.getKey());
                        }
                        record.setScore(entry.getKey(), entry.getValue());
                    }
                }
            }

            if (comment != null) {
                record.setComment(comment);
            }

            record.setUpdatedAt(LocalDateTime.now());
            record.setVersion(record.getVersion() == null ? 0 : record.getVersion() + 1);

            repository.saveEvaluationRecord(record);
            return true;
        } finally {
            lock.unlock();
        }
    }

    public boolean updateSingleDimension(String studentId, String semester, String dimensionCode, Double score) {
        Map<String, Double> scores = new HashMap<>();
        scores.put(dimensionCode, score);
        return updateScores(studentId, semester, scores, null);
    }

    public void batchUpdateClass(String classId, String semester, Map<String, Map<String, Double>> studentScores) {
        List<Student> students = repository.getStudentsByClass(classId);
        Set<String> studentIds = students.stream()
                .map(Student::getStudentId)
                .collect(Collectors.toSet());

        for (Map.Entry<String, Map<String, Double>> entry : studentScores.entrySet()) {
            if (studentIds.contains(entry.getKey())) {
                updateScores(entry.getKey(), semester, entry.getValue(), null);
            }
        }
    }

    public List<EvaluationResult> getClassEvaluationResults(String classId, String semester) {
        List<Student> students = repository.getStudentsByClass(classId);
        List<EvaluationResult> results = new ArrayList<>();
        for (Student student : students) {
            EvaluationResult result = getEvaluationResult(student.getStudentId(), semester);
            if (result != null) {
                results.add(result);
            }
        }
        results.sort(Comparator.comparing(r -> r.getStudent().getStudentId()));
        return results;
    }

    public List<Dimension> getDimensions() {
        return repository.getDimensions();
    }

    public TokenMapping resolveToken(String token) {
        return repository.getTokenMapping(token);
    }

    public String getCurrentSemester() {
        return repository.getCurrentSemester();
    }

    public String getPreviousSemester() {
        return repository.getPreviousSemester();
    }

    public Student getStudentById(String studentId) {
        return repository.getStudentById(studentId);
    }

    public ClassInfo getClassById(String classId) {
        return repository.getClassById(classId);
    }

    public List<ClassInfo> getAllClasses() {
        return repository.getAllClasses();
    }

    public List<Student> getStudentsByClass(String classId) {
        return repository.getStudentsByClass(classId);
    }

    public EvaluationRecord getEvaluationRecord(String studentId, String semester) {
        return repository.getEvaluationRecord(studentId, semester);
    }

    public List<GradeRule> getGradeRules() {
        return repository.getGradeRules();
    }
}
