package com.medrecord.service;

import io.minio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

@Service
public class MinioStorageService {
    private final MinioClient client;
    private final String bucket;

    public MinioStorageService(
            @Value("${medrecord.minio.endpoint}") String endpoint,
            @Value("${medrecord.minio.access-key}") String accessKey,
            @Value("${medrecord.minio.secret-key}") String secretKey,
            @Value("${medrecord.minio.bucket}") String bucket) {
        this.client = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        this.bucket = bucket;
    }

    public void upload(String objectKey, byte[] data, String contentType) {
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            client.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectKey)
                            .stream(new ByteArrayInputStream(data), data.length, -1)
                            .contentType(contentType != null ? contentType : "application/octet-stream")
                            .build()
            );
        } catch (Exception e) {
            throw new IllegalStateException("Failed to upload document to MinIO: " + e.getMessage(), e);
        }
    }

    public byte[] download(String objectKey) {
        try (InputStream is = client.getObject(GetObjectArgs.builder().bucket(bucket).object(objectKey).build())) {
            return is.readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to download document from MinIO: " + e.getMessage(), e);
        }
    }
}
