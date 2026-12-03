package com.niexin.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;

/**
 * 作答明细实体，对应 exam_answer 表。一交卷一道题一条记录。
 */
@TableName("exam_answer")
public class ExamAnswer {

    private Long id;

    /** 所属考试记录 id */
    private Long recordId;

    /** 题目 id */
    private Long questionId;

    /** 考生提交的答案 */
    private String answer;

    /** 本题得分 */
    private BigDecimal score;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }
}
