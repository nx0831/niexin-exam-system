package com.niexin.exam.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;

/**
 * 试卷与题目的关联实体，对应 paper_question 表。
 */
@TableName("paper_question")
public class PaperQuestion {

    private Long id;

    @TableField("paper_id")
    private Long paperId;

    @TableField("question_id")
    private Long questionId;

    /** 分值快照：组卷时把题目分值复制过来，避免日后改题影响历史试卷 */
    @TableField("score_snapshot")
    private BigDecimal scoreSnapshot;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPaperId() {
        return paperId;
    }

    public void setPaperId(Long paperId) {
        this.paperId = paperId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public BigDecimal getScoreSnapshot() {
        return scoreSnapshot;
    }

    public void setScoreSnapshot(BigDecimal scoreSnapshot) {
        this.scoreSnapshot = scoreSnapshot;
    }
}
