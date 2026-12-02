package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;
@TableName("paper")
public class Paper {
    private Long id; private String name;
    @TableField("total_score") private BigDecimal totalScore;
    @TableField("duration_minutes") private Integer durationMinutes;
    @TableField("deleted") private Integer deleted;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public String getName(){return name;} public void setName(String v){this.name=v;}
    public BigDecimal getTotalScore(){return totalScore;} public void setTotalScore(BigDecimal v){this.totalScore=v;}
    public Integer getDurationMinutes(){return durationMinutes;} public void setDurationMinutes(Integer v){this.durationMinutes=v;}
    public Integer getDeleted(){return deleted;} public void setDeleted(Integer v){this.deleted=v;}
}
