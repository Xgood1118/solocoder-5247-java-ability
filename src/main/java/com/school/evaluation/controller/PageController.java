package com.school.evaluation.controller;

import com.school.evaluation.model.*;
import com.school.evaluation.service.EvaluationService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;

@Controller
public class PageController {
    private final EvaluationService evaluationService;

    public PageController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping("/")
    public String index() {
        return "forward:/index.html";
    }

    @GetMapping("/class/{classId}")
    public String classPage(@PathVariable String classId) {
        return "forward:/class.html";
    }

    @GetMapping("/student/{studentId}")
    public String studentPage(@PathVariable String studentId) {
        return "forward:/student.html";
    }

    @GetMapping("/entry")
    public String entryPage() {
        return "forward:/entry.html";
    }

    @GetMapping("/entry/batch")
    public String batchEntryPage() {
        return "forward:/entry-batch.html";
    }

    @GetMapping("/entry/single")
    public String singleDimensionEntryPage() {
        return "forward:/entry-single.html";
    }

    @GetMapping("/t")
    public RedirectView tokenRedirect(@RequestParam String token) {
        TokenMapping mapping = evaluationService.resolveToken(token);
        if (mapping == null) {
            return new RedirectView("/");
        }

        if ("student".equals(mapping.getType())) {
            return new RedirectView("/student/" + mapping.getTargetId());
        } else if ("class".equals(mapping.getType())) {
            return new RedirectView("/class/" + mapping.getTargetId());
        }

        return new RedirectView("/");
    }
}
