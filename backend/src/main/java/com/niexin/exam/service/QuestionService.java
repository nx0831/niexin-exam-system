package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.entity.Question;
import com.niexin.exam.mapper.QuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class QuestionService {
    private final QuestionMapper mapper;

    public QuestionService(QuestionMapper mapper) { this.mapper = mapper; }

    /** 单题新增：重复题干拦截 */
    @Transactional
    public Long add(Question q) {
        if (q.getContent() == null || q.getContent().isBlank()) {
            throw new IllegalArgumentException("题干不能为空");
        }
        Long count = mapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getContent, q.getContent())
                .eq(Question::getDeleted, 0));
        if (count != null && count > 0) {
            throw new IllegalArgumentException("重复题干，已拦截：" + q.getContent());
        }
        if (q.getScore() == null) q.setScore(BigDecimal.ONE);
        mapper.insert(q);
        return q.getId();
    }

    /** 批量导入：逐条校验重复，返回成功数与重复数 */
    @Transactional
    public ImportResult batchImport(List<Question> list) {
        int ok = 0, dup = 0;
        for (Question q : list) {
            if (q.getContent() == null || q.getContent().isBlank()) continue;
            Long count = mapper.selectCount(new LambdaQueryWrapper<Question>()
                    .eq(Question::getContent, q.getContent())
                    .eq(Question::getDeleted, 0));
            if (count != null && count > 0) { dup++; continue; }
            if (q.getScore() == null) q.setScore(BigDecimal.ONE);
            mapper.insert(q);
            ok++;
        }
        return new ImportResult(ok, dup);
    }

    public List<Question> listAll() {
        return mapper.selectList(new LambdaQueryWrapper<Question>().eq(Question::getDeleted, 0));
    }

    public Question getById(Long id) { return mapper.selectById(id); }

    public record ImportResult(int success, int duplicate) {}
}
