package com.school.evaluation.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.school.evaluation.model.*;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Repository
public class JsonDataRepository {
    private final DataStore dataStore;
    private final ObjectMapper objectMapper;

    @Value("${evaluation.seed-file:classpath:data/seed-data.json}")
    private String seedFile;

    @Value("${evaluation.snapshot-file:snapshot/evaluation-snapshot.json}")
    private String snapshotFile;

    public JsonDataRepository(DataStore dataStore) {
        this.dataStore = dataStore;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    @PostConstruct
    public void init() {
        loadData();
    }

    @SuppressWarnings("unchecked")
    private void loadData() {
        File snapshot = new File(snapshotFile);
        if (snapshot.exists() && snapshot.length() > 0) {
            try {
                loadFromSnapshot(snapshot);
                log.info("数据已从快照文件恢复: {}", snapshotFile);
                return;
            } catch (IOException e) {
                log.warn("加载快照文件失败，尝试加载种子数据: {}", e.getMessage());
            }
        }
        loadFromSeed();
    }

    private void loadFromSnapshot(File snapshot) throws IOException {
        Map<String, Object> data = objectMapper.readValue(snapshot, Map.class);
        populateDataStore(data);
    }

    @SuppressWarnings("unchecked")
    private void loadFromSeed() {
        try {
            InputStream inputStream;
            if (seedFile.startsWith("classpath:")) {
                String resourcePath = seedFile.substring("classpath:".length());
                inputStream = getClass().getClassLoader().getResourceAsStream(resourcePath);
                if (inputStream == null) {
                    log.warn("种子数据文件不存在: {}", seedFile);
                    initDefaultData();
                    return;
                }
            } else {
                File file = new File(seedFile);
                if (!file.exists()) {
                    log.warn("种子数据文件不存在: {}", seedFile);
                    initDefaultData();
                    return;
                }
                inputStream = Files.newInputStream(file.toPath());
            }
            Map<String, Object> data = objectMapper.readValue(inputStream, Map.class);
            populateDataStore(data);
            log.info("数据已从种子文件加载");
        } catch (IOException e) {
            log.error("加载种子数据失败，使用默认数据: {}", e.getMessage());
            initDefaultData();
        }
    }

    @SuppressWarnings("unchecked")
    private void populateDataStore(Map<String, Object> data) {
        if (data.containsKey("dimensions")) {
            List<Map<String, Object>> dims = (List<Map<String, Object>>) data.get("dimensions");
            List<Dimension> dimensions = new ArrayList<>();
            for (Map<String, Object> dim : dims) {
                Dimension d = new Dimension();
                d.setCode((String) dim.get("code"));
                d.setName((String) dim.get("name"));
                d.setWeight(((Number) dim.get("weight")).doubleValue());
                d.setMaxScore(dim.containsKey("maxScore") ? ((Number) dim.get("maxScore")).intValue() : 100);
                dimensions.add(d);
            }
            dataStore.setDimensions(dimensions);
        }

        if (data.containsKey("gradeRules")) {
            List<Map<String, Object>> rules = (List<Map<String, Object>>) data.get("gradeRules");
            List<GradeRule> gradeRules = new ArrayList<>();
            for (Map<String, Object> rule : rules) {
                GradeRule g = new GradeRule();
                g.setGrade((String) rule.get("grade"));
                g.setDescription((String) rule.get("description"));
                g.setMinScore(((Number) rule.get("minScore")).doubleValue());
                g.setMaxScore(((Number) rule.get("maxScore")).doubleValue());
                gradeRules.add(g);
            }
            dataStore.setGradeRules(gradeRules);
        }

        if (data.containsKey("classes")) {
            List<Map<String, Object>> clsList = (List<Map<String, Object>>) data.get("classes");
            Map<String, ClassInfo> classes = new ConcurrentHashMap<>();
            for (Map<String, Object> cls : clsList) {
                ClassInfo c = objectMapper.convertValue(cls, ClassInfo.class);
                classes.put(c.getClassId(), c);
            }
            dataStore.setClasses(classes);
        }

        if (data.containsKey("students")) {
            List<Map<String, Object>> stuList = (List<Map<String, Object>>) data.get("students");
            Map<String, Student> students = new ConcurrentHashMap<>();
            for (Map<String, Object> stu : stuList) {
                Student s = objectMapper.convertValue(stu, Student.class);
                students.put(s.getStudentId(), s);
            }
            dataStore.setStudents(students);
        }

        if (data.containsKey("evaluationRecords")) {
            List<Map<String, Object>> records = (List<Map<String, Object>>) data.get("evaluationRecords");
            Map<String, EvaluationRecord> evaluationRecords = new ConcurrentHashMap<>();
            for (Map<String, Object> rec : records) {
                EvaluationRecord r = objectMapper.convertValue(rec, EvaluationRecord.class);
                evaluationRecords.put(r.getRecordId(), r);
            }
            dataStore.setEvaluationRecords(evaluationRecords);
        }

        if (data.containsKey("tokenMappings")) {
            List<Map<String, Object>> tokens = (List<Map<String, Object>>) data.get("tokenMappings");
            Map<String, TokenMapping> tokenMappings = new ConcurrentHashMap<>();
            for (Map<String, Object> t : tokens) {
                TokenMapping tm = objectMapper.convertValue(t, TokenMapping.class);
                tokenMappings.put(tm.getToken(), tm);
            }
            dataStore.setTokenMappings(tokenMappings);
        }

        if (data.containsKey("currentSemester")) {
            dataStore.setCurrentSemester((String) data.get("currentSemester"));
        }
        if (data.containsKey("previousSemester")) {
            dataStore.setPreviousSemester((String) data.get("previousSemester"));
        }
    }

    private void initDefaultData() {
        log.info("使用默认数据初始化");
    }

    public synchronized void saveSnapshot() {
        try {
            Path path = Paths.get(snapshotFile);
            Path parentDir = path.getParent();
            if (parentDir != null && !Files.exists(parentDir)) {
                Files.createDirectories(parentDir);
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("currentSemester", dataStore.getCurrentSemester());
            data.put("previousSemester", dataStore.getPreviousSemester());
            data.put("dimensions", dataStore.getDimensions());
            data.put("gradeRules", dataStore.getGradeRules());
            data.put("classes", new ArrayList<>(dataStore.getClasses().values()));
            data.put("students", new ArrayList<>(dataStore.getStudents().values()));
            data.put("evaluationRecords", new ArrayList<>(dataStore.getEvaluationRecords().values()));
            data.put("tokenMappings", new ArrayList<>(dataStore.getTokenMappings().values()));

            objectMapper.writeValue(path.toFile(), data);
            log.info("快照已保存: {}", snapshotFile);
        } catch (IOException e) {
            log.error("保存快照失败: {}", e.getMessage(), e);
        }
    }

    public List<Dimension> getDimensions() {
        return dataStore.getDimensions();
    }

    public List<GradeRule> getGradeRules() {
        return dataStore.getGradeRules();
    }

    public List<ClassInfo> getAllClasses() {
        return new ArrayList<>(dataStore.getClasses().values());
    }

    public ClassInfo getClassById(String classId) {
        return dataStore.getClasses().get(classId);
    }

    public List<Student> getStudentsByClass(String classId) {
        return dataStore.getStudents().values().stream()
                .filter(s -> classId.equals(s.getClassId()))
                .collect(Collectors.toList());
    }

    public Student getStudentById(String studentId) {
        return dataStore.getStudents().get(studentId);
    }

    public List<Student> getAllStudents() {
        return new ArrayList<>(dataStore.getStudents().values());
    }

    public EvaluationRecord getEvaluationRecord(String studentId, String semester) {
        String recordId = studentId + "_" + semester;
        return dataStore.getEvaluationRecords().get(recordId);
    }

    public synchronized void saveEvaluationRecord(EvaluationRecord record) {
        dataStore.getEvaluationRecords().put(record.getRecordId(), record);
        saveSnapshot();
    }

    public TokenMapping getTokenMapping(String token) {
        return dataStore.getTokenMappings().get(token);
    }

    public String getCurrentSemester() {
        return dataStore.getCurrentSemester();
    }

    public String getPreviousSemester() {
        return dataStore.getPreviousSemester();
    }
}
