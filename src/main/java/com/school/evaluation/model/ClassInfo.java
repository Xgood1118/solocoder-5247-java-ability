package com.school.evaluation.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClassInfo {
    private String classId;
    private String className;
    private int grade;
    private String headTeacher;
    private int studentCount;
}
