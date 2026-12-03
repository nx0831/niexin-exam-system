package com.niexin.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 考试实体，对应 exam 表。记录一次开考的起止时间和状态。
 */
@TableName("exam")
public class Exam {

    private Long id;

    private Long paperId;

    private Long userId;

    /** 开考时间 */
    private LocalDateTime startTime;

    /** 截止时间，由开考时间加试卷时长算出 */
    private LocalDateTime endTime;

    /** 状态：ongoing / submitted / timeout */
    private String status;

    /** 交卷时间 */
    private LocalDateTime submitTime;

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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(LocalDateTime submitTime) {
        this.submitTime = submitTime;
    }
}
