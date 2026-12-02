package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.niexin.exam.entity.ExamRecord;
import com.niexin.exam.mapper.ExamRecordMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/** 记录统计：按考试聚合、分页查询、成绩导出 */
@Service
public class StatService {
    private final ExamRecordMapper mapper;
    public StatService(ExamRecordMapper m) { this.mapper = m; }

    /** 按试卷聚合：参考人数、平均分、最高/最低、及格率 */
    public List<StatRow> aggregate(Long paperId) {
        LambdaQueryWrapper<ExamRecord> w = new LambdaQueryWrapper<ExamRecord>()
                .select(ExamRecord::getPaperId, ExamRecord::getScore);
        if (paperId != null) w.eq(ExamRecord::getPaperId, paperId);
        List<ExamRecord> rows = mapper.selectList(w);
        Map<Long, List<BigDecimal>> grouped = rows.stream()
                .filter(r -> r.getScore() != null)
                .collect(Collectors.groupingBy(ExamRecord::getPaperId,
                        Collectors.mapping(ExamRecord::getScore, Collectors.toList())));
        List<StatRow> out = new ArrayList<>();
        for (Map.Entry<Long, List<BigDecimal>> e : grouped.entrySet()) {
            List<BigDecimal> s = e.getValue();
            BigDecimal sum = s.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avg = sum.divide(BigDecimal.valueOf(s.size()), 2, RoundingMode.HALF_UP);
            BigDecimal max = s.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            BigDecimal min = s.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            long pass = s.stream().filter(v -> v.compareTo(BigDecimal.valueOf(60)) >= 0).count();
            BigDecimal rate = BigDecimal.valueOf(pass)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(s.size()), 2, RoundingMode.HALF_UP);
            out.add(new StatRow(e.getKey(), s.size(), avg, max, min, rate));
        }
        return out;
    }

    /** 成绩导出为 xlsx 字节流 */
    public byte[] exportExcel(Long paperId) throws Exception {
        LambdaQueryWrapper<ExamRecord> w = new LambdaQueryWrapper<>();
        if (paperId != null) w.eq(ExamRecord::getPaperId, paperId);
        List<ExamRecord> rows = mapper.selectList(w);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("成绩");
            String[] headers = {"记录ID", "试卷ID", "考生ID", "总分", "客观题", "主观题", "提交时间", "状态"};
            Row h = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) h.createCell(i).setCellValue(headers[i]);
            for (int i = 0; i < rows.size(); i++) {
                ExamRecord r = rows.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(r.getId());
                row.createCell(1).setCellValue(r.getPaperId());
                row.createCell(2).setCellValue(r.getUserId());
                row.createCell(3).setCellValue(r.getScore() == null ? "" : r.getScore().toPlainString());
                row.createCell(4).setCellValue(r.getObjectiveScore() == null ? "" : r.getObjectiveScore().toPlainString());
                row.createCell(5).setCellValue(r.getSubjectiveScore() == null ? "" : r.getSubjectiveScore().toPlainString());
                row.createCell(6).setCellValue(r.getSubmitTime() == null ? "" : r.getSubmitTime().toString());
                row.createCell(7).setCellValue(r.getStatus() == null ? "" : r.getStatus());
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    public record StatRow(Long paperId, int count, BigDecimal avg, BigDecimal max, BigDecimal min,
                          BigDecimal passRate) {}
}
