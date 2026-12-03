package com.niexin.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 题目分类实体，对应 question_category 表。
 */
@TableName("question_category")
public class Category {

    private Long id;

    private String name;

    /** 逻辑删除标记：0 正常，1 已删除 */
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
