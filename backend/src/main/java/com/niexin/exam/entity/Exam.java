package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
@TableName("exam")
public class Exam {
    private Long id;
    private Long paperId; private Long userId;
    private LocalDateTime startTime; private LocalDateTime endTime;
    private String status; private LocalDateTime submitTime;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public Long getPaperId(){return paperId;} public void setPaperId(Long v){this.paperId=v;}
    public Long getUserId(){return userId;} public void setUserId(Long v){this.userId=v;}
    public LocalDateTime getStartTime(){return startTime;} public void setStartTime(LocalDateTime v){this.startTime=v;}
    public LocalDateTime getEndTime(){return endTime;} public void setEndTime(LocalDateTime v){this.endTime=v;}
    public String getStatus(){return status;} public void setStatus(String v){this.status=v;}
    public LocalDateTime getSubmitTime(){return submitTime;} public void setSubmitTime(LocalDateTime v){this.submitTime=v;}
}
