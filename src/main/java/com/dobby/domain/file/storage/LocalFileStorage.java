package com.dobby.domain.file.storage;

import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** 임시 저장소: 프로젝트 실행 폴더의 uploads/ (S3 연동 전까지) */
@Component
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(@Value("${file.upload-dir:./uploads}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("업로드 폴더를 만들 수 없습니다: " + root, e);
        }
    }

    @Override
    public void save(String storedName, byte[] bytes) {
        try {
            Files.write(resolve(storedName), bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.FILE_SAVE_FAILED);
        }
    }

    @Override
    public Resource load(String storedName) {
        Path path = resolve(storedName);
        if (!Files.isRegularFile(path)) throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
        return new PathResource(path);
    }

    /** 경로 조작(../) 방지: 반드시 root 바로 아래 파일만 */
    private Path resolve(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.getParent().equals(root)) throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
        return path;
    }
}
