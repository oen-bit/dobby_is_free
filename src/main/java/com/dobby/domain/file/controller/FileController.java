package com.dobby.domain.file.controller;

import com.dobby.domain.file.dto.FileResponse;
import com.dobby.domain.file.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    /**
     * 이미지 업로드 (multipart/form-data, 필드명 "files", 한 번에 최대 10장, 장당 10MB).
     * 응답의 fileId 를 하자 기록에, url 을 수리 요청·게시글에 넣으면 된다.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<FileResponse>> upload(@AuthenticationPrincipal Long userId,
                                                     @RequestPart("files") List<MultipartFile> files) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fileService.uploadImages(userId, files));
    }

    /**
     * 이미지 보기. <img src> 에서 바로 쓰도록 인증 없이 열려 있고,
     * 대신 파일명이 추측 불가능한 UUID 라서 URL 을 아는 사람만 볼 수 있다.
     */
    @GetMapping("/{storedName}")
    public ResponseEntity<Resource> view(@PathVariable String storedName) {
        FileService.Download d = fileService.download(storedName);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.file().getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(d.resource());
    }
}
