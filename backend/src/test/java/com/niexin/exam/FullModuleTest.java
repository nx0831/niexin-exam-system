package com.niexin.exam;

import com.niexin.exam.common.RedisSupport;
import com.niexin.exam.entity.*;
import com.niexin.exam.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** 第二周六模块全功能真实测试：连接本机 MySQL(3307) */
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FullModuleTest {

    @Autowired QuestionService questionService;
    @Autowired PaperService paperService;
    @Autowired ExamService examService;
    @Autowired AuthService authService;
    @Autowired StatService statService;
    @Autowired com.niexin.exam.mapper.ExamMapper examMapper;
    @Autowired RedisSupport redisSupport;

    private static Long paperId;
    private static Long subjectiveQid;
    private static Long objectiveQid;
    private static final String USER = "u" + System.nanoTime();
    private static final String TEACHER = "t" + System.nanoTime();
    private static String studentToken;
    private static String teacherToken;

    @Test @Order(1) @DisplayName("M1 分类维护：增删改查")
    void categoryCRUD() {
        String name = "分类_" + System.nanoTime();
        Long id = questionService.addCategory(name);
        assertNotNull(id);
        assertTrue(questionService.listCategories().stream().anyMatch(c -> name.equals(c.getName())));
        assertThrows(IllegalStateException.class, () -> questionService.addCategory(name), "重复分类须拦截");
        questionService.renameCategory(id, name + "_改");
        questionService.deleteCategory(id);
        assertFalse(questionService.listCategories().stream().anyMatch(c -> name.equals(c.getName())));
    }

    @Test @Order(2) @DisplayName("M2 题目增删改查")
    void questionCRUD() {
        Question q = new Question();
        q.setContent("客观_" + System.nanoTime());
        q.setType("SINGLE"); q.setAnswer("A"); q.setScore(new BigDecimal("2.00"));
        objectiveQid = questionService.add(q);
        Question got = questionService.getById(objectiveQid);
        assertEquals("A", got.getAnswer());
        got.setAnswer("B");
        questionService.update(objectiveQid, got);
        assertEquals("B", questionService.getById(objectiveQid).getAnswer());
        assertNotNull(questionService.page(1, 5));
        assertEquals(1, questionService.query("SINGLE", null).stream()
                .filter(x -> objectiveQid.equals(x.getId())).count());
    }

    @Test @Order(3) @DisplayName("M3 Excel 批量导入")
    void excelImport() throws Exception {
        StringBuilder csv = new StringBuilder("题干\t题型\t答案\t分值\t分类id\n");
        String tag = "X" + System.nanoTime();
        for (int i = 0; i < 10; i++) csv.append(tag).append("_").append(i).append("\tSINGLE\tA\t1.00\t\n");
        // 用 POI 生成真实 xlsx
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
             java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream()) {
            var sheet = wb.createSheet();
            var h = sheet.createRow(0);
            String[] heads = {"题干", "题型", "答案", "分值", "分类id"};
            for (int i = 0; i < heads.length; i++) h.createCell(i).setCellValue(heads[i]);
            for (int i = 0; i < 10; i++) {
                var r = sheet.createRow(i + 1);
                r.createCell(0).setCellValue(tag + "_" + i);
                r.createCell(1).setCellValue("SINGLE");
                r.createCell(2).setCellValue("A");
                r.createCell(3).setCellValue(1.0);
            }
            wb.write(bos);
            MockMultipartFile file = new MockMultipartFile("file", "q.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bos.toByteArray());
            QuestionService.ImportResult r = questionService.importExcel(file);
            assertEquals(10, r.success(), "Excel 应成功导入10条");
        }
    }

    @Test @Order(4) @DisplayName("M4 手工组卷 + 随机组卷 + 总分校验")
    void papers() {
        Map<String, Integer> cfg = new LinkedHashMap<>();
        cfg.put("SINGLE", 3);
        Paper p = paperService.generate("随机_" + System.nanoTime(), cfg);
        paperId = p.getId();
        assertEquals(3, paperService.questionsOf(paperId).size());
        assertTrue(paperService.verifyTotalScore(paperId, p.getTotalScore()));

        Question sub = new Question();
        sub.setContent("主观_" + System.nanoTime());
        sub.setType("subjective");
        sub.setAnswer("Spring,MyBatis");
        sub.setScore(new BigDecimal("10.00"));
        subjectiveQid = questionService.add(sub);
        Paper manual = paperService.manual("手工_" + System.nanoTime(), List.of(objectiveQid, subjectiveQid));
        assertEquals(2, paperService.questionsOf(manual.getId()).size());
        assertTrue(paperService.verifyTotalScore(manual.getId(), manual.getTotalScore()),
                "手工组卷总分与快照累加应一致");
    }

    @Test @Order(5) @DisplayName("M5 限时提交 + 防重复开考 + 事务完整")
    void examFlow() {
        Long uid = System.nanoTime() % 1000000;
        Long examId = examService.start(paperId, uid);
        assertNotNull(examId);
        assertNotNull(examService.getExam(examId).getEndTime(), "应计算截止时间");
        assertThrows(IllegalStateException.class, () -> examService.start(paperId, uid));
        Map<Long, String> answers = new HashMap<>();
        answers.put(objectiveQid, "A");
        BigDecimal score = examService.submit(examId, answers);
        assertNotNull(score);
        assertEquals("submitted", examService.getExam(examId).getStatus());
        ExamRecord rec = findRecord(examId);
        assertNotNull(rec, "提交应生成考试记录");
        assertEquals(score, rec.getScore());
        assertFalse(examService.answersOf(rec.getId()).isEmpty(), "应保存作答明细");
        // 增强功能：这道题原答案已改成 B，这里答 A，应进入错题本
        assertFalse(examService.wrongBook(uid).isEmpty(), "答错题目应写入错题本");
    }

    @Test @Order(6) @DisplayName("M6 主观题按规则评分 + BigDecimal 精度")
    void subjectiveGrade() {
        BigDecimal full = new BigDecimal("10.00");
        assertEquals(new BigDecimal("10.00"), examService.subjectiveScore("Spring,MyBatis", "Spring MyBatis", full));
        assertEquals(new BigDecimal("5.00"), examService.subjectiveScore("Spring,MyBatis", "Spring", full));
        assertEquals(new BigDecimal("0.00"), examService.subjectiveScore("Spring,MyBatis", "无相关", full));
    }

    @Test @Order(7) @DisplayName("M7 超时自动处理")
    void timeout() {
        // 构造一条已过期且未提交的考试，验证能被自动处理
        Exam expired = new Exam();
        expired.setPaperId(paperId);
        expired.setUserId(System.nanoTime() % 1000000);
        expired.setStartTime(LocalDateTime.now().minusMinutes(120));
        expired.setEndTime(LocalDateTime.now().minusMinutes(60));
        expired.setStatus("ongoing");
        examMapper.insert(expired);
        int n = examService.handleTimeout();
        assertTrue(n >= 1, "应有至少1场过期考试被自动处理");
        assertEquals("timeout", examService.getExam(expired.getId()).getStatus(), "状态应标记为timeout");
    }

    @Test @Order(8) @DisplayName("M8 登录/令牌失效/越权403")
    void authFlow() {
        authService.register(USER, "Pass@123", "student");
        authService.register(TEACHER, "Pass@123", "teacher");
        var login = authService.login(USER, "Pass@123");
        studentToken = String.valueOf(login.get("token"));
        teacherToken = String.valueOf(authService.login(TEACHER, "Pass@123").get("token"));
        assertEquals("student", login.get("role"));
        assertThrows(com.niexin.exam.common.ApiException.class,
                () -> authService.requireRole(studentToken, "teacher", "admin"), "学生访问教师接口应403");
        assertDoesNotThrow(() -> authService.requireRole(teacherToken, "teacher", "admin"));
        authService.invalidate(teacherToken);
        assertTrue(authService.isInvalid(teacherToken));
        assertTrue(redisSupport.exists("exam:blacklist:" + teacherToken), "令牌失效应写入 Redis 黑名单");
        assertThrows(com.niexin.exam.common.ApiException.class,
                () -> authService.requireRole(teacherToken, "teacher"), "失效令牌须拒绝");
    }

    @Test @Order(9) @DisplayName("M9 统计聚合 + Excel 导出")
    void stats() throws Exception {
        List<StatService.StatRow> rows = statService.aggregate(null);
        assertNotNull(rows);
        byte[] xls = statService.exportExcel(null);
        assertTrue(xls.length > 500, "导出 Excel 应有内容");
    }

    private ExamRecord findRecord(Long examId) {
        var page = examService.page(1, 100000);
        for (ExamRecord r : page.getRecords()) if (examId.equals(r.getExamId())) return r;
        return null;
    }
}
