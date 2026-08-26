package com.innflow.service;

import com.innflow.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录: " + this.uploadRoot, e);
        }
    }

    /**
     * 保存上传文件，返回可访问的相对 URL（/uploads/...）。
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("上传文件为空");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.'));
        }
        String datePart = LocalDate.now().toString().replace("-", "/");
        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
        Path targetDir = uploadRoot.resolve(datePart);
        Path target = targetDir.resolve(fileName);
        try {
            Files.createDirectories(targetDir);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw ApiException.badRequest("文件保存失败：" + e.getMessage());
        }
        return "/uploads/" + datePart + "/" + fileName;
    }
}
