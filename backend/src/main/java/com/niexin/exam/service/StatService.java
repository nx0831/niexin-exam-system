package com.niexin.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.niexin.exam.entity.ExamRecord;
import com.niexin.exam.mapper.ExamRecordMapper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 记录统计业务类。
 * 按试卷聚合成绩，并把考试记录导出成 Excel。
 */
@Service
public class StatService {

    @Autowired
    private ExamRecordMapper mapper;

    /**
     * 按试卷聚合。
     * 统计每份试卷的参考人数、平均分、最高最低分和及格率。
     */
    public List<StatRow> aggregate(Long paperId) {
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(ExamRecord::getPaperId, ExamRecord::getScore);
        if (paperId != null) {
            wrapper.eq(ExamRecord::getPaperId, paperId);
        }
        List<ExamRecord> rows = mapper.selectList(wrapper);

        // 先按试卷 id 分组
        Map<Long, List<BigDecimal>> grouped = new HashMap<>();
        for (ExamRecord record : rows) {
            if (record.getScore() == null) {
                continue;
            }
            List<BigDecimal> scores = grouped.get(record.getPaperId());
            if (scores == null) {
                scores = new ArrayList<>();
                grouped.put(record.getPaperId(), scores);
            }
            scores.add(record.getScore());
        }

        List<StatRow> result = new ArrayList<>();
        for (Map.Entry<Long, List<BigDecimal>> entry : grouped.entrySet()) {
            List<BigDecimal> scores = entry.getValue();
            int count = scores.size();

            BigDecimal sum = BigDecimal.ZERO;
            BigDecimal max = BigDecimal.ZERO;
            BigDecimal min = null;
            int passed = 0;
            for (BigDecimal score : scores) {
                sum = sum.add(score);
                if (score.compareTo(max) > 0) {
                    max = score;
                }
                if (min == null || score.compareTo(min) < 0) {
                    min = score;
                }
                if (score.compareTo(BigDecimal.valueOf(60)) >= 0) {
                    passed++;
                }
            }
            if (min == null) {
                min = BigDecimal.ZERO;
            }
            BigDecimal avg = sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
            BigDecimal passRate = BigDecimal.valueOf(passed)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);

            result.add(new StatRow(entry.getKey(), count, avg, max, min, passRate));
        }
        return result;
    }

    /**
     * 查询全部考试记录，供记录统计接口列出明细。
     */
    public List<ExamRecord> listAll() {
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ExamRecord::getSubmitTime);
        return mapper.selectList(wrapper);
    }

    /**
     * 按考生查询考试记录。
     */
    public List<ExamRecord> listByUser(Long userId) {
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ExamRecord::getUserId, userId);
        wrapper.orderByDesc(ExamRecord::getSubmitTime);
        return mapper.selectList(wrapper);
    }

    /**
     * 分页查询考试记录。
     */
    public Page<ExamRecord> pageRecords(int current, int size) {
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(ExamRecord::getSubmitTime);
        return mapper.selectPage(new Page<>(current, size), wrapper);
    }

    /**
     * 统计考试记录总数。
     */
    public long count() {
        Long n = mapper.selectCount(null);
        return n == null ? 0L : n;
    }

    /**
     * 把考试记录导出成 xlsx 文件，返回字节流。
     */
    public byte[] exportExcel(Long paperId) throws Exception {
        LambdaQueryWrapper<ExamRecord> wrapper = new LambdaQueryWrapper<>();
        if (paperId != null) {
            wrapper.eq(ExamRecord::getPaperId, paperId);
        }
        List<ExamRecord> rows = mapper.selectList(wrapper);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("成绩");
            String[] headers = {"记录ID", "试卷ID", "考生ID", "总分", "客观题", "主观题", "提交时间", "状态"};

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }
            for (int i = 0; i < rows.size(); i++) {
                ExamRecord record = rows.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(record.getId());
                row.createCell(1).setCellValue(record.getPaperId());
                row.createCell(2).setCellValue(record.getUserId());
                row.createCell(3).setCellValue(record.getScore() == null ? "" : record.getScore().toPlainString());
                row.createCell(4).setCellValue(record.getObjectiveScore() == null ? "" : record.getObjectiveScore().toPlainString());
                row.createCell(5).setCellValue(record.getSubjectiveScore() == null ? "" : record.getSubjectiveScore().toPlainString());
                row.createCell(6).setCellValue(record.getSubmitTime() == null ? "" : record.getSubmitTime().toString());
                row.createCell(7).setCellValue(record.getStatus() == null ? "" : record.getStatus());
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    /**
     * 聚合结果的一行。
     */
    public static class StatRow {
        private final Long paperId;
        private final int count;
        private final BigDecimal avg;
        private final BigDecimal max;
        private final BigDecimal min;
        private final BigDecimal passRate;

        public StatRow(Long paperId, int count, BigDecimal avg, BigDecimal max,
                       BigDecimal min, BigDecimal passRate) {
            this.paperId = paperId;
            this.count = count;
            this.avg = avg;
            this.max = max;
            this.min = min;
            this.passRate = passRate;
        }

        public Long getPaperId() {
            return paperId;
        }

        public int getCount() {
            return count;
        }

        public BigDecimal getAvg() {
            return avg;
        }

        public BigDecimal getMax() {
            return max;
        }

        public BigDecimal getMin() {
            return min;
        }

        public BigDecimal getPassRate() {
            return passRate;
        }
    }
}
