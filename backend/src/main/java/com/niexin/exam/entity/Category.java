package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
@TableName("question_category")
public class Category {
    private Long id; private String name; private Integer deleted;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public String getName(){return name;} public void setName(String v){this.name=v;}
    public Integer getDeleted(){return deleted;} public void setDeleted(Integer v){this.deleted=v;}
}
