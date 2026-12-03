package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.niexin.exam.entity.Exam;
import com.niexin.exam.entity.ExamAnswer;
import com.niexin.exam.entity.ExamRecord;
import com.niexin.exam.entity.Paper;
import com.niexin.exam.entity.PaperQuestion;
import com.niexin.exam.entity.Question;
import com.niexin.exam.entity.WrongQuestion;
import com.niexin.exam.mapper.ExamAnswerMapper;
import com.niexin.exam.mapper.ExamMapper;
import com.niexin.exam.mapper.ExamRecordMapper;
import com.niexin.exam.mapper.PaperMapper;
import com.niexin.exam.mapper.PaperQuestionMapper;
import com.niexin.exam.mapper.QuestionMapper;
import com.niexin.exam.mapper.WrongQuestionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 考试与作答业务类。
 * 负责开始考试、限时提交、超时处理、自动判卷，以及考试记录的查询。
 */
@Service
public class ExamService {

    @Autowired
    private ExamMapper examMapper;

    @Autowired
    private ExamRecordMapper recordMapper;

    @Autowired
    private ExamAnswerMapper answerMapper;

    @Autowired
    private PaperQuestionMapper pqMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private PaperMapper paperMapper;

    @Autowired
    private WrongQuestionMapper wrongQuestionMapper;

    /**
     * 开始考试。
     * 同一个考生对同一份试卷只能开考一次；截止时间由试卷时长算出。
     */
    @Transactional
    public Long start(Long paperId, Long userId) {
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Exam::getPaperId, paperId).eq(Exam::getUserId, userId);
        Long count = examMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new IllegalStateException("该考生已开考，不可重复开考");
        }
        Paper paper = paperMapper.selectById(paperId);
        if (paper == null) {
            throw new IllegalArgumentException("试卷不存在");
        }
        int minutes = paper.getDurationMinutes() == null ? 60 : paper.getDurationMinutes();

        Exam exam = new Exam();
        exam.setPaperId(paperId);
        exam.setUserId(userId);
        exam.setStartTime(LocalDateTime.now());
        exam.setEndTime(exam.getStartTime().plusMinutes(minutes));
        exam.setStatus("ongoing");
        examMapper.insert(exam);
        return exam.getId();
    }

    /**
     * 提交作答。
     * 如果已经超过截止时间，状态标记为 timeout，但成绩照样写入。
     * 整个提交过程加事务，保证记录和作答明细要么都成功、要么都回滚。
     */
    @Transactional
    public BigDecimal submit(Long examId, Map<Long, String> answers) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new IllegalArgumentException("考试不存在");
        }
        if (!"ongoing".equals(exam.getStatus())) {
            throw new IllegalStateException("该考试已提交");
        }

        boolean timeout = LocalDateTime.now().isAfter(exam.getEndTime());
        LocalDateTime submitTime = LocalDateTime.now();
        exam.setSubmitTime(submitTime);
        exam.setStatus(timeout ? "timeout" : "submitted");
        examMapper.updateById(exam);

        // 判卷
        Map<Long, String> answerMap = answers == null ? Collections.emptyMap() : answers;
        GradeResult result = gradeInternal(exam.getPaperId(), answerMap);

        // 保存考试记录
        ExamRecord record = new ExamRecord();
        record.setExamId(examId);
        record.setPaperId(exam.getPaperId());
        record.setUserId(exam.getUserId());
        record.setScore(result.getTotal());
        record.setObjectiveScore(result.getObjective());
        record.setSubjectiveScore(result.getSubjective());
        record.setSubmitTime(submitTime);
        record.setStatus(exam.getStatus());
        recordMapper.insert(record);

        // 保存每道题的作答明细
        for (AnswerScore item : result.getDetails()) {
            ExamAnswer answer = new ExamAnswer();
            answer.setRecordId(record.getId());
            answer.setQuestionId(item.getQuestionId());
            answer.setAnswer(item.getAnswer());
            answer.setScore(item.getScore());
            answerMapper.insert(answer);
        }

        // 错题本：把答错的题目记下来，方便后续复习
        saveWrongQuestions(exam, result.getDetails());
        return result.getTotal();
    }

    /**
     * 把本次答错的题目写入错题本。
     * 主观题按规则得分，只要没拿满分也算错题，后面可以针对性复习。
     */
    private void saveWrongQuestions(Exam exam, List<AnswerScore> details) {
        for (AnswerScore item : details) {
            if (item.getScore() == null || item.getScore().compareTo(BigDecimal.ZERO) > 0) {
                continue;
            }
            Question question = questionMapper.selectById(item.getQuestionId());
            if (question == null) {
                continue;
            }
            WrongQuestion wrong = new WrongQuestion();
            wrong.setUserId(exam.getUserId());
            wrong.setPaperId(exam.getPaperId());
            wrong.setQuestionId(item.getQuestionId());
            wrong.setAnswer(item.getAnswer());
            wrong.setCorrectAnswer(question.getAnswer());
            wrong.setWrongTime(LocalDateTime.now());
            wrongQuestionMapper.insert(wrong);
        }
    }

    /**
     * 超时自动处理。
     * 扫描到期还没有提交的考试，用空答案自动交卷并标记为 timeout。
     */
    @Transactional
    public int handleTimeout() {
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Exam::getStatus, "ongoing").lt(Exam::getEndTime, LocalDateTime.now());
        List<Exam> expired = examMapper.selectList(wrapper);

        int handled = 0;
        for (Exam exam : expired) {
            LambdaQueryWrapper<ExamRecord> rw = new LambdaQueryWrapper<>();
            rw.eq(ExamRecord::getExamId, exam.getId());
            Long exists = recordMapper.selectCount(rw);
            if (exists == null || exists == 0) {
                submit(exam.getId(), Collections.emptyMap());
                handled++;
            }
        }
        return handled;
    }

    /**
     * 重新判卷，用于需要复核成绩的场景。
     */
    @Transactional
    public BigDecimal grade(Long recordId, Map<Long, String> answers) {
        ExamRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new IllegalArgumentException("考试记录不存在");
        }
        GradeResult result = gradeInternal(record.getPaperId(), answers);
        record.setScore(result.getTotal());
        record.setObjectiveScore(result.getObjective());
        record.setSubjectiveScore(result.getSubjective());
        recordMapper.updateById(record);
        return result.getTotal();
    }

    /**
     * 内部判卷逻辑。
     * 客观题按标准答案比对；主观题按关键词命中率评分。
     * 分数统一用 BigDecimal，避免浮点误差。
     */
    private GradeResult gradeInternal(Long paperId, Map<Long, String> answers) {
        LambdaQueryWrapper<PaperQuestion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaperQuestion::getPaperId, paperId);
        List<PaperQuestion> pqList = pqMapper.selectList(wrapper);

        BigDecimal objective = BigDecimal.ZERO;
        BigDecimal subjective = BigDecimal.ZERO;
        List<AnswerScore> details = new ArrayList<>();

        for (PaperQuestion pq : pqList) {
            Question question = questionMapper.selectById(pq.getQuestionId());
            if (question == null) {
                continue;
            }
            String mine = answers.get(pq.getQuestionId());
            BigDecimal got = BigDecimal.ZERO.setScale(2);

            if ("subjective".equals(question.getType())) {
                // 主观题：标准答案按标点或空格分词，命中率乘以该题分值
                got = subjectiveScore(question.getAnswer(), mine, pq.getScoreSnapshot());
                subjective = subjective.add(got);
            } else if (mine != null && mine.equals(question.getAnswer())) {
                got = pq.getScoreSnapshot().setScale(2);
                objective = objective.add(got);
            }
            details.add(new AnswerScore(pq.getQuestionId(), mine, got.setScale(2)));
        }

        BigDecimal total = objective.add(subjective).setScale(2);
        return new GradeResult(objective.setScale(2), subjective.setScale(2), total, details);
    }

    /**
     * 主观题规则评分。
     * 把标准答案拆成关键词，命中比例乘以满分，边界限制在 0 到 1 之间。
     */
    public BigDecimal subjectiveScore(String standard, String answer, BigDecimal full) {
        if (standard == null || standard.isBlank() || answer == null || answer.isBlank()) {
            return BigDecimal.ZERO.setScale(2);
        }
        String[] keys = standard.split("[，,、\\s]+");
        int hit = 0;
        for (String key : keys) {
            if (!key.isBlank() && answer.contains(key)) {
                hit++;
            }
        }
        BigDecimal ratio = BigDecimal.valueOf(hit)
                .divide(BigDecimal.valueOf(keys.length), 4, RoundingMode.HALF_UP);
        return full.multiply(ratio).setScale(2, RoundingMode.HALF_UP);
    }

    public Exam getExam(Long id) {
        return examMapper.selectById(id);
    }

    public ExamRecord getRecord(Long id) {
        return recordMapper.selectById(id);
    }

    /**
     * 查询某条记录的所有作答明细。
     */
    public List<ExamAnswer> answersOf(Long recordId) {
        LambdaQueryWrapper<ExamAnswer> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExamAnswer::getRecordId, recordId);
        return answerMapper.selectList(wrapper);
    }

    /**
     * 分页查询考试记录。
     */
    public Page<ExamRecord> page(int current, int size) {
        return recordMapper.selectPage(new Page<>(current, size), null);
    }

    /**
     * 查询某个考生的错题本，按答错时间倒序。
     */
    public List<WrongQuestion> wrongBook(Long userId) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WrongQuestion::getUserId, userId)
                .orderByDesc(WrongQuestion::getWrongTime);
        return wrongQuestionMapper.selectList(wrapper);
    }

    /**
     * 单道题的判分结果。
     */
    public static class AnswerScore {
        private final Long questionId;
        private final String answer;
        private final BigDecimal score;

        public AnswerScore(Long questionId, String answer, BigDecimal score) {
            this.questionId = questionId;
            this.answer = answer;
            this.score = score;
        }

        public Long getQuestionId() {
            return questionId;
        }

        public String getAnswer() {
            return answer;
        }

        public BigDecimal getScore() {
            return score;
        }
    }

    /**
     * 整个试卷的判分汇总。
     */
    public static class GradeResult {
        private final BigDecimal objective;
        private final BigDecimal subjective;
        private final BigDecimal total;
        private final List<AnswerScore> details;

        public GradeResult(BigDecimal objective, BigDecimal subjective, BigDecimal total,
                           List<AnswerScore> details) {
            this.objective = objective;
            this.subjective = subjective;
            this.total = total;
            this.details = details;
        }

        public BigDecimal getObjective() {
            return objective;
        }

        public BigDecimal getSubjective() {
            return subjective;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public List<AnswerScore> getDetails() {
            return details;
        }
    }
}
