package com.niexin.exam.config;

import com.niexin.exam.entity.FileObject;
import com.niexin.exam.mapper.FileObjectMapper;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import io.minio.messages.Bucket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * MinIO 文件存储服务。
 * 负责附件的上传、预览链接和文件列表。
 */
@Service
public class MinioService {

    private final MinioClient client;

    private final FileObjectMapper mapper;

    private final String bucket;

    public MinioService(FileObjectMapper mapper,
                        @Value("${minio.endpoint:http://127.0.0.1:9000}") String endpoint,
                        @Value("${minio.access-key:NOT_CONFIGURED}") String accessKey,
                        @Value("${minio.secret-key:NOT_CONFIGURED}") String secretKey,
                        @Value("${minio.bucket:exam-files}") String bucket) {
        this.mapper = mapper;
        this.bucket = bucket;
        this.client = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }

    /**
     * 确保存储桶存在，不存在就创建。
     */
    public void ensureBucket() throws Exception {
        boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    /**
     * 列出所有存储桶。
     */
    public List<Bucket> listBuckets() throws Exception {
        return client.listBuckets();
    }

    /**
     * 上传附件，返回对象键。
     */
    public String upload(MultipartFile file) throws Exception {
        ensureBucket();
        String key = UUID.randomUUID() + "-" + file.getOriginalFilename();
        client.putObject(PutObjectArgs.builder()
                .bucket(bucket)
                .object(key)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build());

        // 保存上传记录
        FileObject record = new FileObject();
        record.setObjectKey(key);
        record.setBucket(bucket);
        record.setOriginalName(file.getOriginalFilename());
        record.setSize(file.getSize());
        record.setCreatedAt(LocalDateTime.now());
        mapper.insert(record);
        return key;
    }

    /**
     * 生成文件的临时预览链接。
     */
    public String presignedUrl(String key, int minutes) throws Exception {
        return client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Method.GET)
                .bucket(bucket)
                .object(key)
                .expiry(minutes)
                .build());
    }

    /**
     * 查询所有上传记录。
     */
    public List<FileObject> listFiles() {
        return mapper.selectList(null);
    }
}
