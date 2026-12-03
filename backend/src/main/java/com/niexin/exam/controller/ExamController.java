package com.niexin.exam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.niexin.exam.config.MinioService;
import com.niexin.exam.entity.Category;
import com.niexin.exam.entity.ExamRecord;
import com.niexin.exam.entity.FileObject;
import com.niexin.exam.entity.Paper;
import com.niexin.exam.entity.Question;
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

    // ---------------- 题目管理 ----------------

    @Operation(summary = "新增题目")
    @PostMapping("/questions")
    public Long addQuestion(@RequestBody Question question) {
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

    @Operation(summary = "修改题目")
    @PutMapping("/questions/{id}")
    public void updateQuestion(@PathVariable Long id, @RequestBody Question question) {
        questionService.update(id, question);
    }

    @Operation(summary = "删除题目，逻辑删除")
    @DeleteMapping("/questions/{id}")
    public void deleteQuestion(@PathVariable Long id) {
        questionService.delete(id);
    }

    @Operation(summary = "Excel 批量导入题目")
    @PostMapping("/questions/import")
    public QuestionService.ImportResult importExcel(@RequestParam("file") MultipartFile file) throws Exception {
        return questionService.importExcel(file);
    }

    @Operation(summary = "新增分类")
    @PostMapping("/categories")
    public Long addCategory(@RequestParam String name) {
        return questionService.addCategory(name);
    }

    @Operation(summary = "分类列表")
    @GetMapping("/categories")
    public List<Category> listCategories() {
        return questionService.listCategories();
    }

    // ---------------- 试卷管理 ----------------

    @Operation(summary = "按比例随机组卷")
    @PostMapping("/papers/generate")
    public Paper generatePaper(@RequestParam String name,
                               @RequestBody Map<String, Integer> typeCount) {
        return paperService.generate(name, typeCount);
    }

    @Operation(summary = "手工组卷，按指定题目生成")
    @PostMapping("/papers/manual")
    public Paper manualPaper(@RequestParam String name,
                             @RequestBody List<Long> questionIds) {
        return paperService.manual(name, questionIds);
    }

    @Operation(summary = "校验试卷总分")
    @GetMapping("/papers/{id}/verify")
    public boolean verify(@PathVariable Long id, @RequestParam BigDecimal expected) {
        return paperService.verifyTotalScore(id, expected);
    }

    // ---------------- 考试与作答 ----------------

    @Operation(summary = "开始考试")
    @PostMapping("/exams/start")
    public Long start(@RequestParam Long paperId, @RequestParam Long userId) {
        return examService.start(paperId, userId);
    }

    @Operation(summary = "提交作答，含超时处理")
    @PostMapping("/exams/{id}/submit")
    public BigDecimal submit(@PathVariable Long id, @RequestBody Map<Long, String> answers) {
        return examService.submit(id, answers);
    }

    @Operation(summary = "扫描处理超时考试")
    @PostMapping("/exams/timeout")
    public int handleTimeout() {
        return examService.handleTimeout();
    }

    @Operation(summary = "分页查询考试记录")
    @GetMapping("/exams/page")
    public Page<ExamRecord> page(@RequestParam(defaultValue = "1") int current,
                                 @RequestParam(defaultValue = "10") int size) {
        return examService.page(current, size);
    }

    // ---------------- 记录统计与导出 ----------------

    @Operation(summary = "按考试聚合统计")
    @GetMapping("/stats/aggregate")
    public List<StatService.StatRow> aggregate(@RequestParam(required = false) Long paperId) {
        return statService.aggregate(paperId);
    }

    @Operation(summary = "成绩导出 Excel")
    @GetMapping("/stats/export")
    public void export(@RequestParam(required = false) Long paperId, HttpServletResponse resp) throws Exception {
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
    public String upload(@RequestParam("file") MultipartFile file) throws Exception {
        return minioService.upload(file);
    }

    @Operation(summary = "文件列表")
    @GetMapping("/files")
    public List<FileObject> files() {
        return minioService.listFiles();
    }
}
