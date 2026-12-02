package com.dobby.domain.file.storage;

import org.springframework.core.io.Resource;

/**
 * 파일 원본 저장소 추상화.
 * 지금은 LocalFileStorage(서버 폴더)를 쓰고, S3 연동 시 S3FileStorage 구현체를 만들어
 * 빈만 바꾸면 나머지 코드는 그대로 동작한다.
 */
public interface FileStorage {

    void save(String storedName, byte[] bytes);

    Resource load(String storedName);
}
