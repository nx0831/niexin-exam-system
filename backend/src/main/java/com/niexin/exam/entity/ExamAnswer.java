package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
@TableName("exam_answer")
public class ExamAnswer {
    private Long id; private Long recordId; private Long questionId;
    private String answer; private BigDecimal score;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public Long getRecordId(){return recordId;} public void setRecordId(Long v){this.recordId=v;}
    public Long getQuestionId(){return questionId;} public void setQuestionId(Long v){this.questionId=v;}
    public String getAnswer(){return answer;} public void setAnswer(String v){this.answer=v;}
    public BigDecimal getScore(){return score;} public void setScore(BigDecimal v){this.score=v;}
}
