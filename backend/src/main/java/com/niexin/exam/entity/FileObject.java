package com.niexin.exam.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
@TableName("file_object")
public class FileObject {
    private Long id; private String objectKey; private String bucket;
    private String originalName; private Long size; private LocalDateTime createdAt;
    public Long getId(){return id;} public void setId(Long v){this.id=v;}
    public String getObjectKey(){return objectKey;} public void setObjectKey(String v){this.objectKey=v;}
    public String getBucket(){return bucket;} public void setBucket(String v){this.bucket=v;}
    public String getOriginalName(){return originalName;} public void setOriginalName(String v){this.originalName=v;}
    public Long getSize(){return size;} public void setSize(Long v){this.size=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){this.createdAt=v;}
}
