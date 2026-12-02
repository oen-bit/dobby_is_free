package com.dobby.domain.file.service;

import com.dobby.domain.file.dto.FileResponse;
import com.dobby.domain.file.entity.StoredFile;
import com.dobby.domain.file.repository.StoredFileRepository;
import com.dobby.domain.file.storage.FileStorage;
import com.dobby.domain.user.User;
import com.dobby.domain.user.UserRepository;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FileService {

    public static final long MAX_SIZE = 10L * 1024 * 1024; // 10MB
    public static final int MAX_FILES_PER_REQUEST = 10;
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f\\-]{36}\\.(jpg|png|gif|webp|heic)$");

    private final StoredFileRepository fileRepository;
    private final UserRepository userRepository;
    private final FileStorage fileStorage;

    @Transactional
    public List<FileResponse> uploadImages(Long userId, List<MultipartFile> files) {
        if (files == null || files.isEmpty() || files.size() > MAX_FILES_PER_REQUEST) {
            throw new BusinessException(ErrorCode.FILE_EMPTY);
        }
        User uploader = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        return files.stream().map(f -> FileResponse.of(uploadImage(uploader, f))).toList();
    }

    private StoredFile uploadImage(User uploader, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException(ErrorCode.FILE_EMPTY);
        if (file.getSize() > MAX_SIZE) throw new BusinessException(ErrorCode.FILE_TOO_LARGE);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.FILE_SAVE_FAILED);
        }
        ImageType type = ImageType.detect(bytes)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_FILE_TYPE));

        String storedName = UUID.randomUUID() + "." + type.extension;
        fileStorage.save(storedName, bytes);

        return fileRepository.save(StoredFile.builder()
                .uploader(uploader)
                .originalName(safeOriginalName(file.getOriginalFilename()))
                .storedName(storedName)
                .contentType(type.contentType)
                .size((long) bytes.length)
                .sha256(sha256(bytes))
                .build());
    }

    /** 다른 기능(하자 기록 등)에서 첨부 사진을 확인할 때 사용 */
    public List<StoredFile> getOwnedFiles(Long userId, Collection<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) return List.of();
        List<StoredFile> files = fileRepository.findAllById(fileIds);
        boolean allOwned = files.size() == fileIds.stream().distinct().count()
                && files.stream().allMatch(f -> f.isUploadedBy(userId));
        if (!allOwned) throw new BusinessException(ErrorCode.INVALID_PHOTO);
        return files;
    }

    public record Download(StoredFile file, Resource resource) {}

    public Download download(String storedName) {
        if (!STORED_NAME.matcher(storedName).matches()) throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
        StoredFile file = fileRepository.findByStoredName(storedName)
                .orElseThrow(() -> new BusinessException(ErrorCode.FILE_NOT_FOUND));
        return new Download(file, fileStorage.load(storedName));
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String safeOriginalName(String name) {
        if (name == null || name.isBlank()) return "image";
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_");
        return cleaned.length() > 255 ? cleaned.substring(cleaned.length() - 255) : cleaned;
    }
}
