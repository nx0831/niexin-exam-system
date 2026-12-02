package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
@TableName("sys_user")
public class SysUser {
    private Long id; private String username; private String role;
    @TableField("password_hash") private String passwordHash;
    @TableField("deleted") private Integer deleted;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public String getUsername(){return username;} public void setUsername(String v){this.username=v;}
    public String getRole(){return role;} public void setRole(String v){this.role=v;}
    public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String v){this.passwordHash=v;}
    public Integer getDeleted(){return deleted;} public void setDeleted(Integer v){this.deleted=v;}
}
