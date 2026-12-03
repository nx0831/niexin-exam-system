package com.niexin.exam;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.entity.Question;
import com.niexin.exam.mapper.BatchInsertMapper;
import com.niexin.exam.mapper.QuestionMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** 性能对比：逐条 INSERT（优化前） vs 多 VALUES 批量 INSERT + 内存去重（优化后） */
@SpringBootTest
public class PerfCompareTest {

    @Autowired QuestionMapper questionMapper;
    @Autowired BatchInsertMapper batchInsertMapper;

    @Test
    void compareBatchImport() {
        String tag = "P" + System.nanoTime();

        // 优化前：每条查重一次 + 逐条 insert（真实模拟原实现，约 2000 条 SQL）
        List<Question> a = build(tag, "_A", 1000);
        long t0 = System.currentTimeMillis();
        int oldSuccess = 0;
        for (Question q : a) {
            Long count = questionMapper.selectCount(
                    new LambdaQueryWrapper<Question>().eq(Question::getContent, q.getContent()));
            if (count != null && count > 0) {
                continue;
            }
            questionMapper.insert(q);
            oldSuccess++;
        }
        long before = System.currentTimeMillis() - t0;

        // 优化后：一次性读出已有题干到 Set（1 条 SQL），内存去重后一次批量 insert（1 条 SQL）
        List<Question> b = build(tag, "_B", 1000);
        long t1 = System.currentTimeMillis();
        Set<String> existing = questionMapper.selectList(
                new LambdaQueryWrapper<Question>().select(Question::getContent))
                .stream().map(Question::getContent).collect(Collectors.toSet());
        List<Question> fresh = new ArrayList<>();
        for (Question q : b) {
            if (existing.add(q.getContent())) fresh.add(q);
        }
        int ok = fresh.isEmpty() ? 0 : batchInsertMapper.insertBatch(fresh);
        long after = System.currentTimeMillis() - t1;

        System.out.println("[PERF-CMP] 导入1000条 优化前=" + before + "ms 优化后=" + after
                + "ms 提升=" + (before - after) + "ms");
        System.out.println("[PERF-CMP] SQL条数 优化前≈2000 优化后=2 成功=" + ok + "/" + oldSuccess);
    }

    private List<Question> build(String tag, String suffix, int n) {
        List<Question> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Question q = new Question();
            q.setContent(tag + suffix + i);
            q.setType(i % 2 == 0 ? "SINGLE" : "MULTI");
            q.setAnswer("A");
            q.setScore(BigDecimal.ONE);
            list.add(q);
        }
        return list;
    }
}
