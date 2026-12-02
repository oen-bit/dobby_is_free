package com.dobby.domain.defect.entity;

import com.dobby.domain.file.entity.StoredFile;
import com.dobby.domain.lease.entity.Lease;
import com.dobby.domain.user.User;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * 하자 아카이빙 기록. 계약(Lease)에 묶이며, 작성자의 상대방이 확인(동의/이의)한다.
 *
 * - createdAt : 서버가 기록한 시각 (조작 불가한 타임스탬프)
 * - takenAt   : 사진 촬영 시각 (프론트가 EXIF 에서 읽어 보냄, 참고용)
 * - contentHash : 내용 + 사진 SHA-256 을 묶은 지문. 동의 당시 지문과 비교해 이후 변경 여부를 증명
 *
 * 상태: PENDING → AGREED(잠김, 수정 불가)
 *       PENDING → DISPUTED → (작성자가 수정) → PENDING
 */
@Entity
@Table(name = "defects", indexes = @Index(name = "idx_defect_lease_phase", columnList = "lease_id, phase"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Defect {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "defect_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lease_id", nullable = false)
    private Lease lease;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DefectPhase phase;

    /** 위치 (예: 욕실, 주방, 현관) */
    @Column(length = 50)
    private String area;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "taken_at")
    private LocalDateTime takenAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DefectStatus status;

    /** 수정될 때마다 1씩 증가 */
    @Column(nullable = false)
    private int revision;

    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    /** 작성자가 삭제해도 증빙 보존을 위해 행은 남김 (soft delete) */
    @Column(nullable = false)
    private boolean deleted;

    @OneToMany(mappedBy = "defect", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private List<DefectPhoto> photos = new ArrayList<>();

    @OneToMany(mappedBy = "defect", cascade = CascadeType.PERSIST)
    @OrderBy("decidedAt asc")
    private List<DefectConsent> consents = new ArrayList<>();

    @Column(name = "agreed_at")
    private LocalDateTime agreedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Builder
    private Defect(Lease lease, User reporter, DefectPhase phase, String area, String title,
                   String description, LocalDateTime takenAt, List<StoredFile> photoFiles) {
        this.lease = lease;
        this.reporter = reporter;
        this.phase = phase;
        this.area = area;
        this.title = title;
        this.description = description;
        this.takenAt = takenAt;
        this.status = DefectStatus.PENDING;
        this.revision = 1;
        replacePhotos(photoFiles);
        this.contentHash = computeHash();
    }

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // ===== 비즈니스 로직 =====

    public boolean isReportedBy(Long userId) {
        return reporter.getId().equals(userId);
    }

    /** 작성자가 수정 → 새 버전, 다시 상대방 확인 대기 */
    public void update(DefectPhase phase, String area, String title, String description,
                       LocalDateTime takenAt, List<StoredFile> photoFiles) {
        validateEditable();
        this.phase = phase;
        this.area = area;
        this.title = title;
        this.description = description;
        this.takenAt = takenAt;
        replacePhotos(photoFiles);
        this.revision++;
        this.contentHash = computeHash();
        this.status = DefectStatus.PENDING;
    }

    public void delete() {
        validateEditable();
        this.deleted = true;
    }

    /** 상대방 동의 → 잠김 */
    public void agree(User counterpart, String comment) {
        if (status == DefectStatus.AGREED) throw new BusinessException(ErrorCode.DEFECT_ALREADY_DECIDED);
        consents.add(new DefectConsent(this, counterpart, ConsentDecision.AGREE, comment));
        this.status = DefectStatus.AGREED;
        this.agreedAt = LocalDateTime.now();
    }

    /** 상대방 이의 제기 → 작성자가 수정하면 다시 PENDING */
    public void dispute(User counterpart, String comment) {
        if (status != DefectStatus.PENDING) throw new BusinessException(ErrorCode.DEFECT_ALREADY_DECIDED);
        consents.add(new DefectConsent(this, counterpart, ConsentDecision.DISPUTE, comment));
        this.status = DefectStatus.DISPUTED;
    }

    /** 현재 내용이 마지막 동의 당시와 같은지 (위변조 검증) */
    public boolean isIntactSinceAgreement() {
        if (status != DefectStatus.AGREED) return false;
        String recomputed = computeHash();
        return consents.stream()
                .filter(c -> c.getDecision() == ConsentDecision.AGREE)
                .reduce((first, second) -> second)
                .map(c -> c.getContentHash().equals(recomputed))
                .orElse(false);
    }

    private void validateEditable() {
        if (status == DefectStatus.AGREED) throw new BusinessException(ErrorCode.DEFECT_LOCKED);
        if (deleted) throw new BusinessException(ErrorCode.DEFECT_NOT_FOUND);
    }

    private void replacePhotos(List<StoredFile> files) {
        photos.clear();
        if (files == null) return;
        for (int i = 0; i < files.size(); i++) {
            photos.add(new DefectPhoto(this, files.get(i), i));
        }
    }

    /** 내용 + 사진 원본 해시를 하나로 묶은 SHA-256 */
    private String computeHash() {
        StringBuilder sb = new StringBuilder()
                .append(lease.getId()).append('|')
                .append(phase).append('|')
                .append(Objects.toString(area, "")).append('|')
                .append(title).append('|')
                .append(Objects.toString(description, "")).append('|')
                .append(Objects.toString(takenAt, ""));
        photos.forEach(p -> sb.append('|').append(p.getFile().getSha256()));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
