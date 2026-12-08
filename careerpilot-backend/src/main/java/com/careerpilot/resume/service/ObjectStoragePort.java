package com.careerpilot.resume.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ObjectStoragePort {

    String storeFile(MultipartFile file);

    Resource loadAsResource(String objectKey);

    void deleteFile(String objectKey);
}
