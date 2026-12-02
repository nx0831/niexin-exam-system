package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@TableName("exam_record")
public class ExamRecord {
    private Long id;
    @TableField("exam_id") private Long examId;
    @TableField("paper_id") private Long paperId;
    @TableField("user_id") private Long userId;
    private BigDecimal score;
    @TableField("objective_score") private BigDecimal objectiveScore;
    @TableField("subjective_score") private BigDecimal subjectiveScore;
    @TableField("submit_time") private LocalDateTime submitTime;
    private String status;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public Long getExamId(){return examId;} public void setExamId(Long v){this.examId=v;}
    public Long getPaperId(){return paperId;} public void setPaperId(Long v){this.paperId=v;}
    public Long getUserId(){return userId;} public void setUserId(Long v){this.userId=v;}
    public BigDecimal getScore(){return score;} public void setScore(BigDecimal v){this.score=v;}
    public BigDecimal getObjectiveScore(){return objectiveScore;} public void setObjectiveScore(BigDecimal v){this.objectiveScore=v;}
    public BigDecimal getSubjectiveScore(){return subjectiveScore;} public void setSubjectiveScore(BigDecimal v){this.subjectiveScore=v;}
    public LocalDateTime getSubmitTime(){return submitTime;} public void setSubmitTime(LocalDateTime v){this.submitTime=v;}
    public String getStatus(){return status;} public void setStatus(String v){this.status=v;}
}
