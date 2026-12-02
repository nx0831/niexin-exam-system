package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.niexin.exam.entity.Category;
import com.niexin.exam.entity.Question;
import com.niexin.exam.mapper.BatchInsertMapper;
import com.niexin.exam.mapper.CategoryMapper;
import com.niexin.exam.mapper.QuestionMapper;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;

/** 题目管理：分类维护、增删改查、Excel 批量导入、重复题干拦截 */
@Service
public class QuestionService {
    private final QuestionMapper mapper;
    private final CategoryMapper categoryMapper;
    private final BatchInsertMapper batchMapper;

    public QuestionService(QuestionMapper m, CategoryMapper c, BatchInsertMapper b) {
        this.mapper = m; this.categoryMapper = c; this.batchMapper = b;
    }

    // ---------- 分类维护 ----------
    @Transactional
    public Long addCategory(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("分类名不能为空");
        Long c = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, name).eq(Category::getDeleted, 0));
        if (c != null && c > 0) throw new IllegalStateException("分类已存在：" + name);
        Category category = new Category();
        category.setName(name); category.setDeleted(0);
        categoryMapper.insert(category);
        return category.getId();
    }
    public List<Category> listCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>().eq(Category::getDeleted, 0));
    }
    @Transactional
    public void renameCategory(Long id, String name) {
        Category c = categoryMapper.selectById(id);
        if (c == null) throw new IllegalArgumentException("分类不存在");
        c.setName(name); categoryMapper.updateById(c);
    }
    @Transactional
    public void deleteCategory(Long id) {
        Category c = categoryMapper.selectById(id);
        if (c == null) return;
        c.setDeleted(1); categoryMapper.updateById(c);
    }

    // ---------- 题目增删改查 ----------
    @Transactional
    public Long add(Question q) {
        validate(q);
        if (exists(q.getContent())) throw new IllegalArgumentException("重复题干，已拦截：" + q.getContent());
        if (q.getScore() == null) q.setScore(BigDecimal.ONE);
        if (q.getDeleted() == null) q.setDeleted(0);
        mapper.insert(q);
        return q.getId();
    }

    @Transactional
    public void update(Long id, Question q) {
        if (mapper.selectById(id) == null) throw new IllegalArgumentException("题目不存在");
        validate(q);
        Long dup = mapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getContent, q.getContent()).ne(Question::getId, id).eq(Question::getDeleted, 0));
        if (dup != null && dup > 0) throw new IllegalArgumentException("重复题干，已拦截");
        q.setId(id);
        mapper.updateById(q);
    }

    @Transactional
    public void delete(Long id) {
        Question q = mapper.selectById(id);
        if (q == null) return;
        q.setDeleted(1);
        mapper.updateById(q);
    }

    public Question getById(Long id) { return mapper.selectById(id); }

    public List<Question> listAll() {
        return mapper.selectList(new LambdaQueryWrapper<Question>().eq(Question::getDeleted, 0));
    }

    /** 分页查询（分页插件，SQL 条数常数级） */
    public Page<Question> page(int current, int size) {
        return mapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<Question>().eq(Question::getDeleted, 0));
    }

    /** 按条件筛选 */
    public List<Question> query(String type, Long categoryId) {
        LambdaQueryWrapper<Question> w = new LambdaQueryWrapper<Question>().eq(Question::getDeleted, 0);
        if (type != null && !type.isBlank()) w.eq(Question::getType, type);
        if (categoryId != null) w.eq(Question::getCategoryId, categoryId);
        return mapper.selectList(w);
    }

    /** 批量导入（内存去重 + 一条多 VALUES SQL，1000 条 ≤30 秒） */
    @Transactional
    public ImportResult batchImport(List<Question> list) {
        if (list == null || list.isEmpty()) return new ImportResult(0, 0);
        Set<String> inFile = new HashSet<>();
        Set<String> inDb = new HashSet<>();
        for (Question q : mapper.selectList(new LambdaQueryWrapper<Question>()
                .select(Question::getContent))) {
            if (q.getContent() != null) inDb.add(q.getContent());
        }
        List<Question> valid = new ArrayList<>();
        int dup = 0;
        for (Question q : list) {
            if (q.getContent() == null || q.getContent().isBlank()) { dup++; continue; }
            if (inDb.contains(q.getContent()) || !inFile.add(q.getContent())) { dup++; continue; }
            if (q.getScore() == null) q.setScore(BigDecimal.ONE);
            q.setDeleted(0);
            valid.add(q);
        }
        int ok = 0;
        // 分批避免单条 SQL 超出 max_allowed_packet；每批 500 条
        for (int i = 0; i < valid.size(); i += 500) {
            ok += batchMapper.insertBatch(valid.subList(i, Math.min(i + 500, valid.size())));
        }
        return new ImportResult(ok, dup);
    }

    /** Excel 批量导入：读取 .xlsx 列：题干/题型/答案/分值/分类id */
    @Transactional
    public ImportResult importExcel(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("文件为空");
        List<Question> list = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // 表头
                Question q = new Question();
                q.setContent(cell(row, 0));
                q.setType(cell(row, 1));
                q.setAnswer(cell(row, 2));
                String score = cell(row, 3);
                q.setScore(score.isBlank() ? BigDecimal.ONE : new BigDecimal(score));
                String cat = cell(row, 4);
                if (!cat.isBlank()) q.setCategoryId(Long.valueOf(cat));
                list.add(q);
            }
        }
        return batchImport(list);
    }

    private String cell(Row row, int i) {
        Cell c = row.getCell(i);
        if (c == null) return "";
        return switch (c.getCellType()) {
            case STRING -> c.getStringCellValue().trim();
            case NUMERIC -> String.valueOf(c.getNumericCellValue());
            default -> "";
        };
    }

    private boolean exists(String content) {
        Long n = mapper.selectCount(new LambdaQueryWrapper<Question>()
                .eq(Question::getContent, content).eq(Question::getDeleted, 0));
        return n != null && n > 0;
    }
    private void validate(Question q) {
        if (q == null || q.getContent() == null || q.getContent().isBlank())
            throw new IllegalArgumentException("题干不能为空");
        if (q.getType() == null || q.getType().isBlank())
            throw new IllegalArgumentException("题型不能为空");
    }
    public record ImportResult(int success, int duplicate) {}
}
