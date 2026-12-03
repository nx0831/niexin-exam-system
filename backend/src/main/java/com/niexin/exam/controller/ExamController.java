package com.niexin.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.niexin.exam.config.MinioService;
import com.niexin.exam.entity.Category;
import com.niexin.exam.entity.Exam;
import com.niexin.exam.entity.ExamAnswer;
import com.niexin.exam.entity.ExamRecord;
import com.niexin.exam.entity.FileObject;
import com.niexin.exam.entity.Paper;
import com.niexin.exam.entity.PaperQuestion;
import com.niexin.exam.entity.Question;
import com.niexin.exam.entity.WrongQuestion;
import com.niexin.exam.service.AuthService;
import com.niexin.exam.service.ExamService;
import com.niexin.exam.service.PaperService;
import com.niexin.exam.service.QuestionService;
import com.niexin.exam.service.StatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 系统接口控制器。
 * 六个模块：认证、题目、试卷、考试、统计、文件，都从这里对外提供 REST 接口。
 */
@Tag(name = "在线考试系统接口")
@RestController
@RequestMapping("/api")
public class ExamController {

    @Autowired
    private QuestionService questionService;

    @Autowired
    private PaperService paperService;

    @Autowired
    private ExamService examService;

    @Autowired
    private AuthService authService;

    @Autowired
    private StatService statService;

    @Autowired
    private MinioService minioService;

    // ---------------- 认证与用户 ----------------

    @Operation(summary = "注册用户")
    @PostMapping("/auth/register")
    public Long register(@RequestParam String username,
                         @RequestParam String password,
                         @RequestParam(defaultValue = "student") String role) {
        return authService.register(username, password, role);
    }

    @Operation(summary = "登录签发令牌")
    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestParam String username,
                                     @RequestParam String password) {
        return authService.login(username, password);
    }

    @Operation(summary = "令牌失效")
    @PostMapping("/auth/logout")
    public void logout(@RequestHeader(value = "Authorization", required = false) String token) {
        authService.invalidate(token);
    }

    @Operation(summary = "仅教师或管理员可访问，用于验证越权 403")
    @GetMapping("/teacher-only")
    public String teacherOnly(@RequestHeader(value = "Authorization", required = false) String token) {
        authService.requireRole(token, "teacher", "admin");
        return "教师接口访问成功";
    }

    @Operation(summary = "解析当前令牌，查看登录用户")
    @GetMapping("/auth/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String token) {
        return authService.parse(token);
    }

    // ---------------- 题目管理 ----------------

    @Operation(summary = "新增题目")
    @PostMapping("/questions")
    public Long addQuestion(@RequestHeader(value = "Authorization", required = false) String token,
                            @RequestBody Question question) {
        authService.requireRole(token, "teacher", "admin");
        return questionService.add(question);
    }

    @Operation(summary = "题目列表")
    @GetMapping("/questions")
    public List<Question> listQuestions() {
        return questionService.listAll();
    }

    @Operation(summary = "分页查询题目")
    @GetMapping("/questions/page")
    public Page<Question> pageQuestions(@RequestParam(defaultValue = "1") int current,
                                        @RequestParam(defaultValue = "10") int size) {
        return questionService.page(current, size);
    }

    @Operation(summary = "按 id 查询题目")
    @GetMapping("/questions/{id}")
    public Question getQuestion(@PathVariable Long id) {
        return questionService.getById(id);
    }

    @Operation(summary = "按题型和分类筛选题目")
    @GetMapping("/questions/query")
    public List<Question> queryQuestions(@RequestParam(required = false) String type,
                                         @RequestParam(required = false) Long categoryId) {
        return questionService.query(type, categoryId);
    }

    @Operation(summary = "AI 辅助生成题目草稿，不直接入库（增强项）")
    @PostMapping("/questions/ai-draft")
    public List<Question> aiDraft(@RequestHeader(value = "Authorization", required = false) String token,
                                  @RequestParam(required = false) String type,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(defaultValue = "5") int count) {
        authService.requireRole(token, "teacher", "admin");
        return questionService.aiDraft(type, keyword, count);
    }

    @Operation(summary = "修改题目")
    @PutMapping("/questions/{id}")
    public void updateQuestion(@RequestHeader(value = "Authorization", required = false) String token,
                               @PathVariable Long id, @RequestBody Question question) {
        authService.requireRole(token, "teacher", "admin");
        questionService.update(id, question);
    }

    @Operation(summary = "删除题目，逻辑删除")
    @DeleteMapping("/questions/{id}")
    public void deleteQuestion(@RequestHeader(value = "Authorization", required = false) String token,
                               @PathVariable Long id) {
        authService.requireRole(token, "teacher", "admin");
        questionService.delete(id);
    }

    @Operation(summary = "Excel 批量导入题目")
    @PostMapping("/questions/import")
    public QuestionService.ImportResult importExcel(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestParam("file") MultipartFile file) throws Exception {
        authService.requireRole(token, "teacher", "admin");
        return questionService.importExcel(file);
    }

    @Operation(summary = "新增分类")
    @PostMapping("/categories")
    public Long addCategory(@RequestHeader(value = "Authorization", required = false) String token,
                            @RequestParam String name) {
        authService.requireRole(token, "teacher", "admin");
        return questionService.addCategory(name);
    }

    @Operation(summary = "分类列表")
    @GetMapping("/categories")
    public List<Category> listCategories() {
        return questionService.listCategories();
    }

    @Operation(summary = "按 id 查询分类")
    @GetMapping("/categories/{id}")
    public Category getCategory(@PathVariable Long id) {
        return questionService.getCategory(id);
    }

    @Operation(summary = "修改分类名称")
    @PutMapping("/categories/{id}")
    public void renameCategory(@RequestHeader(value = "Authorization", required = false) String token,
                               @PathVariable Long id, @RequestParam String name) {
        authService.requireRole(token, "teacher", "admin");
        questionService.renameCategory(id, name);
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/categories/{id}")
    public void deleteCategory(@RequestHeader(value = "Authorization", required = false) String token,
                               @PathVariable Long id) {
        authService.requireRole(token, "teacher", "admin");
        questionService.deleteCategory(id);
    }

    // ---------------- 试卷管理 ----------------

    @Operation(summary = "按比例随机组卷")
    @PostMapping("/papers/generate")
    public Paper generatePaper(@RequestHeader(value = "Authorization", required = false) String token,
                               @RequestParam String name,
                               @RequestBody Map<String, Integer> typeCount) {
        authService.requireRole(token, "teacher", "admin");
        return paperService.generate(name, typeCount);
    }

    @Operation(summary = "手工组卷，按指定题目生成")
    @PostMapping("/papers/manual")
    public Paper manualPaper(@RequestHeader(value = "Authorization", required = false) String token,
                             @RequestParam String name,
                             @RequestBody List<Long> questionIds) {
        authService.requireRole(token, "teacher", "admin");
        return paperService.manual(name, questionIds);
    }

    @Operation(summary = "校验试卷总分")
    @GetMapping("/papers/{id}/verify")
    public boolean verify(@PathVariable Long id, @RequestParam BigDecimal expected) {
        return paperService.verifyTotalScore(id, expected);
    }

    @Operation(summary = "按 id 查询试卷")
    @GetMapping("/papers/{id}")
    public Paper getPaper(@PathVariable Long id) {
        return paperService.getById(id);
    }

    @Operation(summary = "试卷列表")
    @GetMapping("/papers")
    public List<Paper> listPapers() {
        return paperService.listAll();
    }

    @Operation(summary = "查询试卷包含的题目")
    @GetMapping("/papers/{id}/questions")
    public List<PaperQuestion> paperQuestions(@PathVariable Long id) {
        return paperService.questionsOf(id);
    }

    @Operation(summary = "删除试卷")
    @DeleteMapping("/papers/{id}")
    public void deletePaper(@RequestHeader(value = "Authorization", required = false) String token,
                            @PathVariable Long id) {
        authService.requireRole(token, "teacher", "admin");
        paperService.delete(id);
    }

    // ---------------- 考试与作答 ----------------

    @Operation(summary = "开始考试")
    @PostMapping("/exams/start")
    public Long start(@RequestHeader(value = "Authorization", required = false) String token,
                      @RequestParam Long paperId, @RequestParam Long userId) {
        authService.requireRole(token, "student", "teacher", "admin");
        return examService.start(paperId, userId);
    }

    @Operation(summary = "提交作答，含超时处理")
    @PostMapping("/exams/{id}/submit")
    public BigDecimal submit(@RequestHeader(value = "Authorization", required = false) String token,
                             @PathVariable Long id, @RequestBody Map<Long, String> answers) {
        authService.requireRole(token, "student", "teacher", "admin");
        return examService.submit(id, answers);
    }

    @Operation(summary = "扫描处理超时考试")
    @PostMapping("/exams/timeout")
    public int handleTimeout(@RequestHeader(value = "Authorization", required = false) String token) {
        authService.requireRole(token, "teacher", "admin");
        return examService.handleTimeout();
    }

    @Operation(summary = "分页查询考试记录")
    @GetMapping("/exams/page")
    public Page<ExamRecord> page(@RequestParam(defaultValue = "1") int current,
                                 @RequestParam(defaultValue = "10") int size) {
        return examService.page(current, size);
    }

    @Operation(summary = "按 id 查询考试")
    @GetMapping("/exams/{id}")
    public Exam getExam(@PathVariable Long id) {
        return examService.getExam(id);
    }

    @Operation(summary = "按 id 查询考试记录")
    @GetMapping("/exams/records/{id}")
    public ExamRecord getRecord(@PathVariable Long id) {
        return examService.getRecord(id);
    }

    @Operation(summary = "查询某次考试的作答明细")
    @GetMapping("/exams/records/{id}/answers")
    public List<ExamAnswer> answersOf(@PathVariable Long id) {
        return examService.answersOf(id);
    }

    @Operation(summary = "手动触发判卷，供补判使用")
    @PostMapping("/exams/{id}/grade")
    public BigDecimal grade(@PathVariable Long id, @RequestBody Map<Long, String> answers) {
        return examService.grade(id, answers);
    }

    @Operation(summary = "查询我的错题本（增强功能）")
    @GetMapping("/wrong-questions")
    public List<WrongQuestion> wrongQuestions(@RequestParam Long userId) {
        return examService.wrongBook(userId);
    }

    // ---------------- 记录统计与导出 ----------------

    @Operation(summary = "按考试聚合统计")
    @GetMapping("/stats/aggregate")
    public List<StatService.StatRow> aggregate(@RequestParam(required = false) Long paperId) {
        return statService.aggregate(paperId);
    }

    @Operation(summary = "查询全部考试记录明细")
    @GetMapping("/stats/records")
    public List<ExamRecord> statRecords() {
        return statService.listAll();
    }

    @Operation(summary = "按考生查询考试记录")
    @GetMapping("/stats/records/user")
    public List<ExamRecord> recordsByUser(@RequestParam Long userId) {
        return statService.listByUser(userId);
    }

    @Operation(summary = "分页查询考试记录明细")
    @GetMapping("/stats/records/page")
    public Page<ExamRecord> recordsPage(@RequestParam(defaultValue = "1") int current,
                                        @RequestParam(defaultValue = "10") int size) {
        return statService.pageRecords(current, size);
    }

    @Operation(summary = "统计考试记录总数")
    @GetMapping("/stats/count")
    public long statCount() {
        return statService.count();
    }

    @Operation(summary = "成绩导出 Excel")
    @GetMapping("/stats/export")
    public void export(@RequestHeader(value = "Authorization", required = false) String token,
                       @RequestParam(required = false) Long paperId, HttpServletResponse resp) throws Exception {
        authService.requireRole(token, "teacher", "admin");
        byte[] data = statService.exportExcel(paperId);
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String fileName = URLEncoder.encode("成绩导出.xlsx", StandardCharsets.UTF_8);
        resp.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName);
        resp.setContentLength(data.length);
        resp.getOutputStream().write(data);
    }

    // ---------------- 文件存储 ----------------

    @Operation(summary = "上传附件到 MinIO")
    @PostMapping("/files/upload")
    public String upload(@RequestHeader(value = "Authorization", required = false) String token,
                         @RequestParam("file") MultipartFile file) throws Exception {
        authService.requireRole(token, "teacher", "admin");
        return minioService.upload(file);
    }

    @Operation(summary = "文件列表")
    @GetMapping("/files")
    public List<FileObject> files() {
        return minioService.listFiles();
    }
}
