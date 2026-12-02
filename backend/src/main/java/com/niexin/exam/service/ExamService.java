package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.niexin.exam.entity.*;
import com.niexin.exam.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** 考试与作答：开始考试、限时提交、超时处理、事务完整、客观题+主观题判卷 */
@Service
public class ExamService {
    private final ExamMapper examMapper;
    private final ExamRecordMapper recordMapper;
    private final ExamAnswerMapper answerMapper;
    private final PaperQuestionMapper pqMapper;
    private final QuestionMapper questionMapper;
    private final PaperMapper paperMapper;

    public ExamService(ExamMapper e, ExamRecordMapper r, ExamAnswerMapper a,
                       PaperQuestionMapper pq, QuestionMapper q, PaperMapper p) {
        this.examMapper = e; this.recordMapper = r; this.answerMapper = a;
        this.pqMapper = pq; this.questionMapper = q; this.paperMapper = p;
    }

    /** 开始考试：同一考生同一试卷不可重复开考；按试卷时长计算截止时间 */
    @Transactional
    public Long start(Long paperId, Long userId) {
        Long count = examMapper.selectCount(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getPaperId, paperId).eq(Exam::getUserId, userId));
        if (count != null && count > 0) throw new IllegalStateException("该考生已开考，不可重复开考");
        Paper paper = paperMapper.selectById(paperId);
        if (paper == null) throw new IllegalArgumentException("试卷不存在");
        int minutes = paper.getDurationMinutes() == null ? 60 : paper.getDurationMinutes();
        Exam exam = new Exam();
        exam.setPaperId(paperId); exam.setUserId(userId);
        exam.setStartTime(LocalDateTime.now());
        exam.setEndTime(exam.getStartTime().plusMinutes(minutes));
        exam.setStatus("ongoing");
        examMapper.insert(exam);
        return exam.getId();
    }

    /** 提交作答：超时自动判 timeout，仍写入成绩但状态标记超时；事务保证明细与记录一致 */
    @Transactional
    public BigDecimal submit(Long examId, Map<Long, String> answers) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) throw new IllegalArgumentException("考试不存在");
        if (!"ongoing".equals(exam.getStatus())) throw new IllegalStateException("该考试已提交");

        boolean timeout = LocalDateTime.now().isAfter(exam.getEndTime());
        LocalDateTime submitTime = LocalDateTime.now();
        exam.setSubmitTime(submitTime);
        exam.setStatus(timeout ? "timeout" : "submitted");
        examMapper.updateById(exam);

        // 判卷
        GradeResult g = gradeInternal(exam.getPaperId(), answers == null ? Map.of() : answers);

        ExamRecord rec = new ExamRecord();
        rec.setExamId(examId);
        rec.setPaperId(exam.getPaperId());
        rec.setUserId(exam.getUserId());
        rec.setScore(g.total());
        rec.setObjectiveScore(g.objective());
        rec.setSubjectiveScore(g.subjective());
        rec.setSubmitTime(submitTime);
        rec.setStatus(exam.getStatus());
        recordMapper.insert(rec);

        for (AnswerScore a : g.details()) {
            ExamAnswer ea = new ExamAnswer();
            ea.setRecordId(rec.getId());
            ea.setQuestionId(a.questionId());
            ea.setAnswer(a.answer());
            ea.setScore(a.score());
            answerMapper.insert(ea);
        }
        return g.total();
    }

    /** 超时自动处理：扫描到期未提交考试，自动提交（空答案）并标记 timeout */
    @Transactional
    public int handleTimeout() {
        List<Exam> expired = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, "ongoing").lt(Exam::getEndTime, LocalDateTime.now()));
        int n = 0;
        for (Exam e : expired) {
            Long exists = recordMapper.selectCount(new LambdaQueryWrapper<ExamRecord>()
                    .eq(ExamRecord::getExamId, e.getId()));
            if (exists == null || exists == 0) { submit(e.getId(), Map.of()); n++; }
        }
        return n;
    }

    /** 自动判卷：客观题按答案比对；主观题按关键词命中比例评分；BigDecimal 保证精度 */
    @Transactional
    public BigDecimal grade(Long recordId, Map<Long, String> answers) {
        ExamRecord rec = recordMapper.selectById(recordId);
        if (rec == null) throw new IllegalArgumentException("考试记录不存在");
        GradeResult g = gradeInternal(rec.getPaperId(), answers);
        rec.setScore(g.total());
        rec.setObjectiveScore(g.objective());
        rec.setSubjectiveScore(g.subjective());
        recordMapper.updateById(rec);
        return g.total();
    }

    private GradeResult gradeInternal(Long paperId, Map<Long, String> answers) {
        List<PaperQuestion> pqList = pqMapper.selectList(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, paperId));
        BigDecimal objective = BigDecimal.ZERO, subjective = BigDecimal.ZERO;
        List<AnswerScore> details = new ArrayList<>();
        for (PaperQuestion pq : pqList) {
            Question q = questionMapper.selectById(pq.getQuestionId());
            if (q == null) continue;
            String mine = answers.get(pq.getQuestionId());
            BigDecimal got = BigDecimal.ZERO.setScale(2);
            if ("subjective".equals(q.getType())) {
                // 主观题按规则评分：标准答案按逗号/空格分词，命中率×该题分值
                got = subjectiveScore(q.getAnswer(), mine, pq.getScoreSnapshot());
                subjective = subjective.add(got);
            } else if (mine != null && mine.equals(q.getAnswer())) {
                got = pq.getScoreSnapshot().setScale(2);
                objective = objective.add(got);
            }
            details.add(new AnswerScore(pq.getQuestionId(), mine, got.setScale(2)));
        }
        BigDecimal total = objective.add(subjective).setScale(2);
        return new GradeResult(objective.setScale(2), subjective.setScale(2), total, details);
    }

    /** 主观题规则评分：关键词命中率 × 分值，边界按 0~1 截断，避免浮点误差 */
    public BigDecimal subjectiveScore(String standard, String answer, BigDecimal full) {
        if (standard == null || standard.isBlank() || answer == null || answer.isBlank())
            return BigDecimal.ZERO.setScale(2);
        String[] keys = standard.split("[，,、\\s]+");
        int hit = 0;
        for (String k : keys) {
            if (!k.isBlank() && answer.contains(k)) hit++;
        }
        BigDecimal ratio = BigDecimal.valueOf(hit)
                .divide(BigDecimal.valueOf(keys.length), 4, java.math.RoundingMode.HALF_UP);
        return full.multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public Exam getExam(Long id) { return examMapper.selectById(id); }
    public ExamRecord getRecord(Long id) { return recordMapper.selectById(id); }
    public List<ExamAnswer> answersOf(Long recordId) {
        return answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, recordId));
    }

    /** 分页查询记录（分页插件） */
    public Page<ExamRecord> page(int current, int size) {
        return recordMapper.selectPage(new Page<>(current, size), null);
    }

    private record AnswerScore(Long questionId, String answer, BigDecimal score) {}
    private record GradeResult(BigDecimal objective, BigDecimal subjective, BigDecimal total,
                               List<AnswerScore> details) {}
}
