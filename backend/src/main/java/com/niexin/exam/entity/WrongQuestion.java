package com.niexin.exam.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 错题本实体，对应 wrong_question 表。
 * 这是参考视频补充的增强功能：每次交卷后把答错的题目记下来，方便后续复习。
 */
@TableName("wrong_question")
public class WrongQuestion {

    private Long id;

    /** 考生 id */
    private Long userId;

    /** 试卷 id */
    private Long paperId;

    /** 题目 id */
    private Long questionId;

    /** 考生当时提交的答案 */
    private String answer;

    /** 标准答案，复习时对照用 */
    private String correctAnswer;

    /** 答错时间 */
    private LocalDateTime wrongTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public LocalDateTime getWrongTime() {
        return wrongTime;
    }

    public void setWrongTime(LocalDateTime wrongTime) {
        this.wrongTime = wrongTime;
    }
}
