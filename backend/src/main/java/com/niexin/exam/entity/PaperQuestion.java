package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;
@TableName("paper_question")
public class PaperQuestion {
    private Long id;
    @TableField("paper_id") private Long paperId;
    @TableField("question_id") private Long questionId;
    @TableField("score_snapshot") private BigDecimal scoreSnapshot;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public Long getPaperId(){return paperId;} public void setPaperId(Long v){this.paperId=v;}
    public Long getQuestionId(){return questionId;} public void setQuestionId(Long v){this.questionId=v;}
    public BigDecimal getScoreSnapshot(){return scoreSnapshot;} public void setScoreSnapshot(BigDecimal v){this.scoreSnapshot=v;}
}
