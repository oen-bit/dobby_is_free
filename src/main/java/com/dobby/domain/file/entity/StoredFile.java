package com.dobby.domain.file.entity;

import com.dobby.domain.user.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 업로드된 파일의 메타데이터. 원본은 FileStorage(지금은 로컬 폴더, 이후 S3)에 저장한다.
 * sha256 은 업로드 순간의 파일 지문 → 나중에 원본이 바뀌었는지(위변조) 확인하는 근거가 된다.
 */
@Entity
@Table(name = "stored_files")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoredFile {

    public static final String URL_PREFIX = "/api/v1/files/";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "file_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploader_id", nullable = false)
    private User uploader;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    /** 저장 파일명 (UUID.확장자) — 추측할 수 없는 이름 */
    @Column(name = "stored_name", nullable = false, unique = true, length = 64)
    private String storedName;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(nullable = false)
    private Long size;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder
    private StoredFile(User uploader, String originalName, String storedName,
                       String contentType, Long size, String sha256) {
        this.uploader = uploader;
        this.originalName = originalName;
        this.storedName = storedName;
        this.contentType = contentType;
        this.size = size;
        this.sha256 = sha256;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public String getUrl() {
        return URL_PREFIX + storedName;
    }

    public boolean isUploadedBy(Long userId) {
        return uploader.getId().equals(userId);
    }
}
