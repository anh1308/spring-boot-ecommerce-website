package com.fpoly.java5.services;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageUploadServices {

    private final String UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/";

    public String save(MultipartFile file) throws IOException {
        if (file.isEmpty()) return null;

        File folder = new File(UPLOAD_DIR);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        File dest = new File(UPLOAD_DIR + fileName);
        file.transferTo(dest);

        return fileName;
    }
}