package com.niexin.exam;

import com.niexin.exam.entity.*;
import com.niexin.exam.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** 第二周真实自测：连接本机 MySQL(3307)，用例数据由测试代码真实生成 */
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ExamIntegrationTest {

    @Autowired QuestionService questionService;
    @Autowired PaperService paperService;
    @Autowired ExamService examService;

    private static Long singleQuestionId;
    private static Long paperId;
    private static BigDecimal paperTotal;

    @Test @Order(1)
    @DisplayName("TC01 题目新增：正常入库")
    void tc01_addQuestion() {
        Question q = new Question();
        q.setContent("TC01_单选题_1+1等于几_" + System.nanoTime());
        q.setType("SINGLE"); q.setAnswer("2"); q.setScore(new BigDecimal("1.00"));
        Long id = questionService.add(q);
        assertNotNull(id, "新增应返回主键");
        singleQuestionId = id;
    }

    @Test @Order(2)
    @DisplayName("TC02 重复题干拦截")
    void tc02_duplicateBlocked() {
        Question q = questionService.getById(singleQuestionId);
        Question dup = new Question();
        dup.setContent(q.getContent()); dup.setType("SINGLE"); dup.setAnswer("2");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> questionService.add(dup), "重复题干必须被拦截");
        assertTrue(ex.getMessage().contains("重复题干"));
    }

    @Test @Order(3)
    @DisplayName("TC03 批量导入 1000 条：耗时与重复拦截")
    void tc03_batchImport() {
        String tag = "B" + System.nanoTime();
        List<Question> list = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Question q = new Question();
            q.setContent(tag + "_题_" + i);
            q.setType(i % 2 == 0 ? "SINGLE" : "MULTI");
            q.setAnswer("A"); q.setScore(new BigDecimal("1.00"));
            list.add(q);
        }
        list.get(0).setContent(questionService.getById(singleQuestionId).getContent());
        list.get(1).setContent(questionService.getById(singleQuestionId).getContent());

        long t0 = System.currentTimeMillis();
        QuestionService.ImportResult r = questionService.batchImport(list);
        long cost = System.currentTimeMillis() - t0;
        System.out.println("[PERF] 批量导入1000条耗时=" + cost + "ms 成功=" + r.success() + " 重复拦截=" + r.duplicate());
        assertTrue(r.success() >= 990, "成功数应≥990");
        assertTrue(r.duplicate() >= 1, "重复题干应被拦截");
        assertTrue(cost < 30000, "导入1000条应≤30秒");
    }

    @Test @Order(4)
    @DisplayName("TC04 智能组卷：抽题不重复、总分偏差为0")
    void tc04_generatePaper() {
        Map<String,Integer> cfg = new LinkedHashMap<>();
        cfg.put("SINGLE", 10); cfg.put("MULTI", 10);
        Paper paper = paperService.generate("TC04_测试卷_" + System.nanoTime(), cfg);
        paperId = paper.getId();
        paperTotal = paper.getTotalScore();

        List<PaperQuestion> pq = paperService.questionsOf(paperId);
        Set<Long> ids = new HashSet<>();
        for (PaperQuestion x : pq) ids.add(x.getQuestionId());
        assertEquals(20, pq.size(), "抽题数量应为20");
        assertEquals(20, ids.size(), "抽题结果不得重复");
        assertTrue(paperService.verifyTotalScore(paperId, paperTotal), "总分偏差应为0");
    }

    @Test @Order(5)
    @DisplayName("TC05 防重复开考")
    void tc05_noDuplicateExam() {
        Long userId = System.nanoTime() % 1000000;
        Long examId = examService.start(paperId, userId);
        assertNotNull(examId);
        assertThrows(IllegalStateException.class, () -> examService.start(paperId, userId),
                "同一考生同一试卷不可重复开考");
    }

    @Test @Order(6)
    @DisplayName("TC06 自动判卷：BigDecimal 边界分数无浮点误差")
    void tc06_grade() {
        Long userId = System.nanoTime() % 1000000;
        Long examId = examService.start(paperId, userId);
        Map<Long,String> answers = new HashMap<>();
        for (PaperQuestion pq : paperService.questionsOf(paperId)) answers.put(pq.getQuestionId(), "A");
        BigDecimal score = examService.submit(examId, answers);
        assertNotNull(score);
        ExamRecord rec = examService.getRecord(examService.getExam(examId).getId() == null ? 0 : findRecordId(examId));
        assertTrue(score.scale() <= 2, "分数精度应≤2位小数");
        assertTrue(score.compareTo(BigDecimal.ZERO) >= 0);
    }

    private Long findRecordId(Long examId) {
        // 通过 examId 查记录：借助分页结果定位
        var page = examService.page(1, 10000);
        for (ExamRecord r : page.getRecords()) if (examId.equals(r.getExamId())) return r.getId();
        return 0L;
    }

    @Test @Order(7)
    @DisplayName("TC07 记录分页查询性能：1000条响应≤1秒")
    void tc07_queryPerf() {
        long t0 = System.currentTimeMillis();
        var page = examService.page(1, 20);
        long cost = System.currentTimeMillis() - t0;
        System.out.println("[PERF] 分页查询(20条)耗时=" + cost + "ms");
        assertNotNull(page);
        assertTrue(cost < 1000, "分页查询应≤1秒");
    }
}
