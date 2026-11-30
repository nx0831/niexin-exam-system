package com.niexin.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;

@TableName("question")
public class Question {
    private Long id;
    @TableField("category_id") private Long categoryId;
    private String content;
    private String type;
    private String answer;
    private BigDecimal score;
    @TableField("deleted") private Integer deleted;
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Long getCategoryId(){return categoryId;} public void setCategoryId(Long v){this.categoryId=v;}
    public String getContent(){return content;} public void setContent(String v){this.content=v;}
    public String getType(){return type;} public void setType(String v){this.type=v;}
    public String getAnswer(){return answer;} public void setAnswer(String v){this.answer=v;}
    public BigDecimal getScore(){return score;} public void setScore(BigDecimal v){this.score=v;}
    public Integer getDeleted(){return deleted;} public void setDeleted(Integer v){this.deleted=v;}
}
