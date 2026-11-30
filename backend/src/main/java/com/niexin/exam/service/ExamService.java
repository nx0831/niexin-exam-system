package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.entity.*;
import com.niexin.exam.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ExamService {
    private final ExamRecordMapper recordMapper;
    private final PaperQuestionMapper pqMapper;
    private final QuestionMapper questionMapper;

    public ExamService(ExamRecordMapper r, PaperQuestionMapper pq, QuestionMapper q) {
        this.recordMapper = r; this.pqMapper = pq; this.questionMapper = q;
    }

    /** 开始考试：同一考生同一试卷不可重复开考（唯一索引 + 前置校验） */
    @Transactional
    public Long start(Long paperId, Long userId) {
        Long count = recordMapper.selectCount(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getPaperId, paperId).eq(ExamRecord::getUserId, userId));
        if (count != null && count > 0) throw new IllegalStateException("该考生已开考，不可重复开考");
        ExamRecord rec = new ExamRecord();
        rec.setPaperId(paperId); rec.setUserId(userId);
        recordMapper.insert(rec);
        return rec.getId();
    }

    /** 自动判卷：客观题按答案比对，BigDecimal 累加，无浮点误差 */
    @Transactional
    public BigDecimal grade(Long recordId, Map<Long, String> answers) {
        ExamRecord rec = recordMapper.selectById(recordId);
        if (rec == null) throw new IllegalArgumentException("考试记录不存在");
        List<PaperQuestion> pqList = pqMapper.selectList(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, rec.getPaperId()));
        BigDecimal score = BigDecimal.ZERO;
        for (PaperQuestion pq : pqList) {
            Question q = questionMapper.selectById(pq.getQuestionId());
            if (q == null) continue;
            String mine = answers.get(pq.getQuestionId());
            if (mine != null && mine.equals(q.getAnswer())) {
                score = score.add(pq.getScoreSnapshot());
            }
        }
        rec.setScore(score);
        rec.setSubmitTime(LocalDateTime.now());
        recordMapper.updateById(rec);
        return score;
    }

    public ExamRecord getRecord(Long id) { return recordMapper.selectById(id); }

    public List<ExamRecord> page(int current, int size) {
        return recordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .last("LIMIT " + size + " OFFSET " + (current - 1) * size));
    }
}
