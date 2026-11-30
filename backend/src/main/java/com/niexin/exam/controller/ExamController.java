package com.niexin.exam.controller;

import com.niexin.exam.entity.*;
import com.niexin.exam.service.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ExamController {
    private final QuestionService questionService;
    private final PaperService paperService;
    private final ExamService examService;

    public ExamController(QuestionService q, PaperService p, ExamService e) {
        this.questionService = q; this.paperService = p; this.examService = e;
    }

    @PostMapping("/questions")
    public Long addQuestion(@RequestBody Question q) { return questionService.add(q); }

    @GetMapping("/questions")
    public List<Question> listQuestions() { return questionService.listAll(); }

    @PostMapping("/papers/generate")
    public Paper generatePaper(@RequestParam String name, @RequestBody Map<String,Integer> typeCount) {
        return paperService.generate(name, typeCount);
    }

    @GetMapping("/papers/{id}/verify")
    public boolean verify(@PathVariable Long id, @RequestParam BigDecimal expected) {
        return paperService.verifyTotalScore(id, expected);
    }

    @PostMapping("/exams/start")
    public Long start(@RequestParam Long paperId, @RequestParam Long userId) {
        return examService.start(paperId, userId);
    }

    @PostMapping("/exams/{id}/grade")
    public BigDecimal grade(@PathVariable Long id, @RequestBody Map<Long,String> answers) {
        return examService.grade(id, answers);
    }

    @GetMapping("/exams/page")
    public List<ExamRecord> page(@RequestParam(defaultValue="1") int current,
                                 @RequestParam(defaultValue="10") int size) {
        return examService.page(current, size);
    }
}
