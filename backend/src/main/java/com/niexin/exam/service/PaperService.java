package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.entity.Paper;
import com.niexin.exam.entity.PaperQuestion;
import com.niexin.exam.entity.Question;
import com.niexin.exam.mapper.PaperMapper;
import com.niexin.exam.mapper.PaperQuestionMapper;
import com.niexin.exam.mapper.QuestionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 试卷管理业务类。
 * 支持手工组卷和按比例随机组卷，并保证同一份试卷里不出现重复题目。
 */
@Service
public class PaperService {

    @Autowired
    private PaperMapper paperMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private PaperQuestionMapper pqMapper;

    /**
     * 按比例随机组卷。
     * typeCount 里 key 是题型，value 是要抽的题数，比如 SINGLE -> 10。
     */
    @Transactional
    public Paper generate(String name, Map<String, Integer> typeCount) {
        List<PaperQuestion> picked = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        Set<Long> used = new HashSet<>();

        for (Map.Entry<String, Integer> entry : typeCount.entrySet()) {
            String type = entry.getKey();
            int need = entry.getValue();
            // 先查这个题型下的所有题目，再打乱顺序随机抽
            LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Question::getType, type).eq(Question::getDeleted, 0);
            List<Question> pool = questionMapper.selectList(wrapper);
            Collections.shuffle(pool);

            int taken = 0;
            for (Question q : pool) {
                if (taken >= need) {
                    break;
                }
                if (used.contains(q.getId())) {
                    continue; // 同一份卷子不重复出题
                }
                used.add(q.getId());
                PaperQuestion pq = new PaperQuestion();
                pq.setQuestionId(q.getId());
                pq.setScoreSnapshot(q.getScore() == null ? BigDecimal.ONE : q.getScore());
                picked.add(pq);
                total = total.add(pq.getScoreSnapshot());
                taken++;
            }
            if (taken < need) {
                throw new IllegalStateException("题库不足：" + type + " 需要 " + need + " 实际 " + taken);
            }
        }

        Paper paper = new Paper();
        paper.setName(name);
        paper.setTotalScore(total);
        paper.setDeleted(0);
        paperMapper.insert(paper);

        for (PaperQuestion pq : picked) {
            pq.setPaperId(paper.getId());
            pqMapper.insert(pq);
        }
        return paper;
    }

    /**
     * 手工组卷：按传入的题目 id 列表生成试卷。
     */
    @Transactional
    public Paper manual(String name, List<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            throw new IllegalArgumentException("题目列表不能为空");
        }
        BigDecimal total = BigDecimal.ZERO;
        List<PaperQuestion> picked = new ArrayList<>();
        Set<Long> used = new HashSet<>();

        for (Long id : questionIds) {
            if (!used.add(id)) {
                continue; // 去重
            }
            Question q = questionMapper.selectById(id);
            if (q == null || Integer.valueOf(1).equals(q.getDeleted())) {
                throw new IllegalArgumentException("题目不存在：" + id);
            }
            PaperQuestion pq = new PaperQuestion();
            pq.setQuestionId(id);
            pq.setScoreSnapshot(q.getScore() == null ? BigDecimal.ONE : q.getScore());
            picked.add(pq);
            total = total.add(pq.getScoreSnapshot());
        }

        Paper paper = new Paper();
        paper.setName(name);
        paper.setTotalScore(total);
        paper.setDeleted(0);
        paperMapper.insert(paper);

        for (PaperQuestion pq : picked) {
            pq.setPaperId(paper.getId());
            pqMapper.insert(pq);
        }
        return paper;
    }

    /**
     * 校验试卷总分。把分值快照累加后与设定值比较，偏差必须为 0。
     */
    public boolean verifyTotalScore(Long paperId, BigDecimal expected) {
        LambdaQueryWrapper<PaperQuestion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaperQuestion::getPaperId, paperId);
        List<PaperQuestion> list = pqMapper.selectList(wrapper);

        BigDecimal sum = BigDecimal.ZERO;
        for (PaperQuestion pq : list) {
            sum = sum.add(pq.getScoreSnapshot());
        }
        return sum.compareTo(expected) == 0;
    }

    /**
     * 查询某份试卷包含的所有题目。
     */
    public List<PaperQuestion> questionsOf(Long paperId) {
        LambdaQueryWrapper<PaperQuestion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PaperQuestion::getPaperId, paperId);
        return pqMapper.selectList(wrapper);
    }

    /**
     * 按 id 查询试卷。
     */
    public Paper getById(Long id) {
        return paperMapper.selectById(id);
    }

    /**
     * 查询所有未删除的试卷。
     */
    public List<Paper> listAll() {
        LambdaQueryWrapper<Paper> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Paper::getDeleted, 0);
        return paperMapper.selectList(wrapper);
    }

    /**
     * 删除试卷，逻辑删除。
     */
    @Transactional
    public void delete(Long id) {
        Paper paper = paperMapper.selectById(id);
        if (paper == null) {
            return;
        }
        paper.setDeleted(1);
        paperMapper.updateById(paper);
    }
}
