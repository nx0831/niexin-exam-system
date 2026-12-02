package com.niexin.exam.config;

import com.niexin.exam.entity.FileObject;
import com.niexin.exam.mapper.FileObjectMapper;
import io.minio.*;
import io.minio.messages.Bucket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** MinIO 文件存储：附件上传/下载/列表 */
@Service
public class MinioService {
    private final MinioClient client;
    private final FileObjectMapper mapper;
    private final String bucket;

    public MinioService(FileObjectMapper mapper,
                        @Value("${minio.endpoint:http://127.0.0.1:9000}") String endpoint,
                        @Value("${minio.access-key:minioadmin}") String ak,
                        @Value("${minio.secret-key:minioadmin}") String sk,
                        @Value("${minio.bucket:exam-files}") String bucket) {
        this.mapper = mapper;
        this.bucket = bucket;
        this.client = MinioClient.builder().endpoint(endpoint).credentials(ak, sk).build();
    }

    /** 确保存储桶存在 */
    public void ensureBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build()))
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
    }

    public List<Bucket> listBuckets() throws Exception { return client.listBuckets(); }

    /** 上传附件，返回对象键 */
    public String upload(MultipartFile file) throws Exception {
        ensureBucket();
        String key = UUID.randomUUID() + "-" + file.getOriginalFilename();
        client.putObject(PutObjectArgs.builder()
                .bucket(bucket).object(key)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType()).build());
        FileObject f = new FileObject();
        f.setObjectKey(key); f.setBucket(bucket);
        f.setOriginalName(file.getOriginalFilename());
        f.setSize(file.getSize()); f.setCreatedAt(LocalDateTime.now());
        mapper.insert(f);
        return key;
    }

    public String presignedUrl(String key, int minutes) throws Exception {
        return client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(io.minio.http.Method.GET).bucket(bucket).object(key)
                .expiry(minutes).build());
    }

    public List<FileObject> listFiles() {
        return mapper.selectList(null);
    }
}
