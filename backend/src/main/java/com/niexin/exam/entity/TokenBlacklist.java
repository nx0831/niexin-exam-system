package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
@TableName("token_blacklist")
public class TokenBlacklist {
    private Long id; private String token; private LocalDateTime createdAt;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public String getToken(){return token;} public void setToken(String v){this.token=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
}
