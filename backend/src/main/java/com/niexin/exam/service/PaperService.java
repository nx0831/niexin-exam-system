package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.entity.Paper;
import com.niexin.exam.entity.PaperQuestion;
import com.niexin.exam.entity.Question;
import com.niexin.exam.mapper.PaperMapper;
import com.niexin.exam.mapper.PaperQuestionMapper;
import com.niexin.exam.mapper.QuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class PaperService {
    private final PaperMapper paperMapper;
    private final QuestionMapper questionMapper;
    private final PaperQuestionMapper pqMapper;

    public PaperService(PaperMapper p, QuestionMapper q, PaperQuestionMapper pq) {
        this.paperMapper = p; this.questionMapper = q; this.pqMapper = pq;
    }

    /** 按比例随机抽题：无重复、总分校验偏差为 0 */
    @Transactional
    public Paper generate(String name, Map<String, Integer> typeCount) {
        List<PaperQuestion> picked = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> used = new HashSet<>();

        for (Map.Entry<String, Integer> e : typeCount.entrySet()) {
            String type = e.getKey();
            int n = e.getValue();
            List<Question> pool = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                    .eq(Question::getType, type).eq(Question::getDeleted, 0));
            Collections.shuffle(pool);
            int taken = 0;
            for (Question q : pool) {
                if (taken >= n) break;
                if (used.contains(q.getId())) continue;
                used.add(q.getId());
                PaperQuestion pq = new PaperQuestion();
                pq.setQuestionId(q.getId());
                pq.setScoreSnapshot(q.getScore() == null ? BigDecimal.ONE : q.getScore());
                picked.add(pq);
                total = total.add(pq.getScoreSnapshot());
                taken++;
            }
            if (taken < n) throw new IllegalStateException("题库不足：" + type + " 需要 " + n + " 实际 " + taken);
        }

        Paper paper = new Paper();
        paper.setName(name);
        paper.setTotalScore(total);
        paperMapper.insert(paper);
        for (PaperQuestion pq : picked) {
            pq.setPaperId(paper.getId());
            pqMapper.insert(pq);
        }
        return paper;
    }

    /** 校验试卷总分与设定值偏差为 0 */
    public boolean verifyTotalScore(Long paperId, BigDecimal expected) {
        List<PaperQuestion> list = pqMapper.selectList(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, paperId));
        BigDecimal sum = list.stream().map(PaperQuestion::getScoreSnapshot)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.compareTo(expected) == 0;
    }

    public List<PaperQuestion> questionsOf(Long paperId) {
        return pqMapper.selectList(new LambdaQueryWrapper<PaperQuestion>()
                .eq(PaperQuestion::getPaperId, paperId));
    }
}
