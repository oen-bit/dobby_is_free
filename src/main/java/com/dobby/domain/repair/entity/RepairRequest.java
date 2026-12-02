package com.dobby.domain.repair.entity;

import com.dobby.domain.user.User;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 세입자가 올리는 하자 수리 요청 (= 견적 요청서).
 * 주변 수리업체가 이 요청을 보고 견적(RepairBid)을 제출한다.
 *
 * 상태 흐름: OPEN → MATCHED → IN_PROGRESS → COMPLETED
 *           OPEN/MATCHED → CANCELLED
 */
@Entity
@Table(
        name = "repair_requests",
        indexes = @Index(name = "idx_repair_status_location", columnList = "status, latitude, longitude")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "repair_request_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    /** 하자 아카이빙 기록과 연결할 때 사용 (선택) */
    @Column(name = "defect_id")
    private Long defectId;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RepairCategory category;

    /** 동 단위 지역명 (예: "서울 동대문구 회기동") — 모든 주변 업체에게 공개 */
    @Column(name = "region_name", nullable = false, length = 100)
    private String regionName;

    /** 상세 주소 — 채택된 업체에게만 공개 */
    @Column(name = "address_detail", nullable = false, length = 200)
    private String addressDetail;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "preferred_date")
    private LocalDate preferredDate;

    /** 희망 예산 상한 (원, 선택) */
    @Column(name = "budget_max")
    private Integer budgetMax;

    /** 사진 URL (S3 연동 후 S3 URL 저장) */
    @ElementCollection
    @CollectionTable(name = "repair_request_images", joinColumns = @JoinColumn(name = "repair_request_id"))
    @OrderColumn(name = "image_order")
    @Column(name = "image_url", length = 500)
    private List<String> imageUrls = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RepairRequestStatus status;

    @Column(name = "accepted_bid_id")
    private Long acceptedBidId;

    /** 동시 채택 방지용 낙관적 락 */
    @Version
    private Long version;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Builder
    private RepairRequest(User requester, Long defectId, String title, String description,
                          RepairCategory category, String regionName, String addressDetail,
                          Double latitude, Double longitude, LocalDate preferredDate,
                          Integer budgetMax, List<String> imageUrls) {
        this.requester = requester;
        this.defectId = defectId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.regionName = regionName;
        this.addressDetail = addressDetail;
        this.latitude = latitude;
        this.longitude = longitude;
        this.preferredDate = preferredDate;
        this.budgetMax = budgetMax;
        if (imageUrls != null) this.imageUrls.addAll(imageUrls);
        this.status = RepairRequestStatus.OPEN;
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

    public boolean isOwnedBy(Long userId) {
        return requester.getId().equals(userId);
    }

    public boolean isOpen() {
        return status == RepairRequestStatus.OPEN;
    }

    public void validateOpen() {
        if (!isOpen()) throw new BusinessException(ErrorCode.REPAIR_REQUEST_NOT_OPEN);
    }

    /** 견적 채택 → 업체 선정 */
    public void match(Long bidId) {
        validateOpen();
        this.status = RepairRequestStatus.MATCHED;
        this.acceptedBidId = bidId;
    }

    /** 채택된 업체가 수리 시작 */
    public void startWork() {
        if (status != RepairRequestStatus.MATCHED) {
            throw new BusinessException(ErrorCode.INVALID_REPAIR_STATUS);
        }
        this.status = RepairRequestStatus.IN_PROGRESS;
    }

    /** 세입자가 수리 완료 확인 (업체가 '시작'을 안 눌렀어도 완료 처리 가능) */
    public void complete() {
        if (status != RepairRequestStatus.MATCHED && status != RepairRequestStatus.IN_PROGRESS) {
            throw new BusinessException(ErrorCode.INVALID_REPAIR_STATUS);
        }
        this.status = RepairRequestStatus.COMPLETED;
    }

    public void cancel() {
        if (status != RepairRequestStatus.OPEN && status != RepairRequestStatus.MATCHED) {
            throw new BusinessException(ErrorCode.INVALID_REPAIR_STATUS);
        }
        this.status = RepairRequestStatus.CANCELLED;
    }

    public boolean isClosed() {
        return status == RepairRequestStatus.COMPLETED || status == RepairRequestStatus.CANCELLED;
    }
}
