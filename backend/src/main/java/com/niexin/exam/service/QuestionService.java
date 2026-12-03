package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.niexin.exam.common.RedisSupport;
import com.niexin.exam.entity.Category;
import com.niexin.exam.entity.Question;
import com.niexin.exam.mapper.BatchInsertMapper;
import com.niexin.exam.mapper.CategoryMapper;
import com.niexin.exam.mapper.QuestionMapper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 题目管理业务类。
 * 包含分类维护、题目增删改查，以及 Excel 批量导入。
 */
@Service
public class QuestionService {

    @Autowired
    private QuestionMapper mapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private BatchInsertMapper batchMapper;

    @Autowired
    private RedisSupport redisSupport;

    @Autowired
    private ObjectMapper objectMapper;

    /** 分类列表缓存键，分类有变更时主动删掉 */
    private static final String CATEGORY_CACHE_KEY = "exam:cache:categories";

    /**
     * 新增分类。同名分类不允许重复添加。
     */
    @Transactional
    public Long addCategory(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("分类名不能为空");
        }
        Long count = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, name)
                .eq(Category::getDeleted, 0));
        if (count != null && count > 0) {
            throw new IllegalStateException("分类已存在：" + name);
        }
        Category category = new Category();
        category.setName(name);
        category.setDeleted(0);
        categoryMapper.insert(category);
        redisSupport.delete(CATEGORY_CACHE_KEY);
        return category.getId();
    }

    /**
     * 查询所有未删除的分类。
     * 分类变化不频繁，按任务书要求用 Redis 缓存，减少重复查询。
     */
    public List<Category> listCategories() {
        String cached = redisSupport.get(CATEGORY_CACHE_KEY);
        if (cached != null && !cached.isBlank()) {
            try {
                List<Category> list = objectMapper.readValue(cached, new TypeReference<List<Category>>() {
                });
                if (list != null) {
                    return list;
                }
            } catch (Exception ignored) {
                // 缓存内容坏了就重新查库
            }
        }
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getDeleted, 0);
        List<Category> list = categoryMapper.selectList(wrapper);
        try {
            redisSupport.set(CATEGORY_CACHE_KEY, objectMapper.writeValueAsString(list), 300);
        } catch (Exception ignored) {
            // 序列化失败不影响主流程
        }
        return list;
    }

    /**
     * 修改分类名称。
     */
    @Transactional
    public void renameCategory(Long id, String name) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new IllegalArgumentException("分类不存在");
        }
        category.setName(name);
        categoryMapper.updateById(category);
        redisSupport.delete(CATEGORY_CACHE_KEY);
    }

    /**
     * 删除分类，这里用逻辑删除。
     */
    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            return;
        }
        category.setDeleted(1);
        categoryMapper.updateById(category);
        redisSupport.delete(CATEGORY_CACHE_KEY);
    }

    /**
     * 新增题目。题干不能为空，且不允许重复题干。
     */
    @Transactional
    public Long add(Question question) {
        validate(question);
        if (exists(question.getContent())) {
            throw new IllegalArgumentException("重复题干，已拦截：" + question.getContent());
        }
        if (question.getScore() == null) {
            question.setScore(BigDecimal.ONE);
        }
        if (question.getDeleted() == null) {
            question.setDeleted(0);
        }
        mapper.insert(question);
        return question.getId();
    }

    /**
     * 修改题目。同样要检查题干是否和其它题目重复。
     */
    @Transactional
    public void update(Long id, Question question) {
        if (mapper.selectById(id) == null) {
            throw new IllegalArgumentException("题目不存在");
        }
        validate(question);
        Long duplicate = mapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getContent, question.getContent())
                .ne(Question::getId, id)
                .eq(Question::getDeleted, 0));
        if (duplicate != null && duplicate > 0) {
            throw new IllegalArgumentException("重复题干，已拦截");
        }
        question.setId(id);
        mapper.updateById(question);
    }

    /**
     * 删除题目，逻辑删除。
     */
    @Transactional
    public void delete(Long id) {
        Question question = mapper.selectById(id);
        if (question == null) {
            return;
        }
        question.setDeleted(1);
        mapper.updateById(question);
    }

    /**
     * 按 id 查询题目。
     */
    public Question getById(Long id) {
        return mapper.selectById(id);
    }

    /**
     * 查询所有未删除的题目。
     */
    public List<Question> listAll() {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getDeleted, 0);
        return mapper.selectList(wrapper);
    }

    /**
     * 分页查询，分页交给 MyBatis-Plus 的分页插件处理。
     */
    public Page<Question> page(int current, int size) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getDeleted, 0);
        return mapper.selectPage(new Page<>(current, size), wrapper);
    }

    /**
     * 按题型和分类筛选题目。
     */
    public List<Question> query(String type, Long categoryId) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getDeleted, 0);
        if (type != null && !type.isBlank()) {
            wrapper.eq(Question::getType, type);
        }
        if (categoryId != null) {
            wrapper.eq(Question::getCategoryId, categoryId);
        }
        return mapper.selectList(wrapper);
    }

    /**
     * 批量导入题目。
     * 先把数据库中已有题干读进内存去重，再用一条多 VALUES 的 SQL 插入，
     * 这样 SQL 条数是常数级，1000 条导入远低于 30 秒。
     */
    @Transactional
    public ImportResult batchImport(List<Question> list) {
        if (list == null || list.isEmpty()) {
            return new ImportResult(0, 0);
        }
        // 数据库里已有的题干
        Set<String> inDb = new HashSet<>();
        List<Question> existQuestions = mapper.selectList(new LambdaQueryWrapper<Question>()
                .select(Question::getContent));
        for (Question q : existQuestions) {
            if (q.getContent() != null) {
                inDb.add(q.getContent());
            }
        }
        // 本次文件内的题干，顺便去重
        Set<String> inFile = new HashSet<>();
        List<Question> valid = new ArrayList<>();
        int duplicate = 0;
        for (Question q : list) {
            if (q.getContent() == null || q.getContent().isBlank()) {
                duplicate++;
                continue;
            }
            if (inDb.contains(q.getContent()) || !inFile.add(q.getContent())) {
                duplicate++;
                continue;
            }
            if (q.getScore() == null) {
                q.setScore(BigDecimal.ONE);
            }
            q.setDeleted(0);
            valid.add(q);
        }
        // 每 500 条一批，避免单条 SQL 超过 max_allowed_packet
        int success = 0;
        for (int i = 0; i < valid.size(); i += 500) {
            int end = Math.min(i + 500, valid.size());
            success += batchMapper.insertBatch(valid.subList(i, end));
        }
        return new ImportResult(success, duplicate);
    }

    /**
     * 导入 Excel。表格列依次是：题干、题型、答案、分值、分类id。
     */
    @Transactional
    public ImportResult importExcel(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件为空");
        }
        List<Question> questions = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                if (row.getRowNum() == 0) {
                    continue; // 跳过表头
                }
                Question q = new Question();
                q.setContent(cell(row, 0));
                q.setType(cell(row, 1));
                q.setAnswer(cell(row, 2));
                String score = cell(row, 3);
                q.setScore(score.isBlank() ? BigDecimal.ONE : new BigDecimal(score));
                String categoryId = cell(row, 4);
                if (!categoryId.isBlank()) {
                    q.setCategoryId(Long.valueOf(categoryId));
                }
                questions.add(q);
            }
        }
        return batchImport(questions);
    }

    /**
     * 读取单元格内容，字符串和数字分别处理。
     */
    private String cell(Row row, int index) {
        Cell cell = row.getCell(index);
        if (cell == null) {
            return "";
        }
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                return String.valueOf(cell.getNumericCellValue());
            default:
                return "";
        }
    }

    /**
     * 判断题干是否已经存在。
     */
    private boolean exists(String content) {
        Long count = mapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getContent, content)
                .eq(Question::getDeleted, 0));
        return count != null && count > 0;
    }

    /**
     * 校验题目必填项。
     */
    private void validate(Question question) {
        if (question == null || question.getContent() == null || question.getContent().isBlank()) {
            throw new IllegalArgumentException("题干不能为空");
        }
        if (question.getType() == null || question.getType().isBlank()) {
            throw new IllegalArgumentException("题型不能为空");
        }
    }

    /**
     * 按 id 查询分类，给分类详情接口用。
     */
    public Category getCategory(Long id) {
        return categoryMapper.selectById(id);
    }

    /**
     * AI 辅助出题草稿（增强项）。
     * 第一周定的是不接付费 SDK，所以这里在本地用模板生成草稿，
     * 只返回不入库，老师确认后再走新增题目接口，避免草稿直接污染题库。
     */
    public List<Question> aiDraft(String type, String keyword, int count) {
        if (count <= 0 || count > 20) {
            throw new IllegalArgumentException("一次生成数量建议在 1 到 20 之间");
        }
        String key = keyword == null || keyword.isBlank() ? "Java 基础" : keyword.trim();
        String questionType = type == null || type.isBlank() ? "SINGLE" : type;
        String[] templates = {
                "关于%s，下面说法正确的是？",
                "下列关于%s的描述，错误的是？",
                "%s的主要特点不包括下面哪一项？"
        };
        List<Question> drafts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Question q = new Question();
            q.setType(questionType);
            q.setContent(String.format(templates[i % templates.length], key) + "（草稿" + (i + 1) + "）");
            q.setAnswer("A");
            q.setScore(BigDecimal.ONE);
            q.setDeleted(0);
            drafts.add(q);
        }
        return drafts;
    }

    /**
     * 导入结果：成功条数和被拦截的重复条数。
     */
    public static class ImportResult {
        private final int success;
        private final int duplicate;

        public ImportResult(int success, int duplicate) {
            this.success = success;
            this.duplicate = duplicate;
        }

        public int getSuccess() {
            return success;
        }

        public int getDuplicate() {
            return duplicate;
        }

        // 保留这两个方法，方便测试里直接取值
        public int success() {
            return success;
        }

        public int duplicate() {
            return duplicate;
        }
    }
}
