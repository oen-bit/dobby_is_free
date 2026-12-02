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

/**
 * 수리업체가 수리 요청에 제출하는 견적(입찰).
 * 한 업체는 한 요청에 견적 1개만 가질 수 있다 (수정·철회·재제출은 같은 행을 갱신).
 */
@Entity
@Table(
        name = "repair_bids",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_bid_request_company",
                columnNames = {"repair_request_id", "company_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairBid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bid_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repair_request_id", nullable = false)
    private RepairRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private User company;

    /** 견적 금액 (원) */
    @Column(nullable = false)
    private Integer price;

    @Column(length = 1000)
    private String message;

    /** 예상 작업 기간 (일) */
    @Column(name = "estimated_days")
    private Integer estimatedDays;

    /** 방문 가능일 */
    @Column(name = "available_date")
    private LocalDate availableDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BidStatus status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Builder
    private RepairBid(RepairRequest request, User company, Integer price, String message,
                      Integer estimatedDays, LocalDate availableDate) {
        this.request = request;
        this.company = company;
        this.price = price;
        this.message = message;
        this.estimatedDays = estimatedDays;
        this.availableDate = availableDate;
        this.status = BidStatus.PENDING;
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

    public boolean isOwnedBy(Long companyId) {
        return company.getId().equals(companyId);
    }

    private void validatePending() {
        if (status != BidStatus.PENDING) throw new BusinessException(ErrorCode.BID_NOT_PENDING);
    }

    public void update(Integer price, String message, Integer estimatedDays, LocalDate availableDate) {
        validatePending();
        this.price = price;
        this.message = message;
        this.estimatedDays = estimatedDays;
        this.availableDate = availableDate;
    }

    /** 철회했던 견적을 다시 제출 */
    public void resubmit(Integer price, String message, Integer estimatedDays, LocalDate availableDate) {
        if (status != BidStatus.WITHDRAWN) throw new BusinessException(ErrorCode.BID_ALREADY_SUBMITTED);
        this.status = BidStatus.PENDING;
        update(price, message, estimatedDays, availableDate);
    }

    public void withdraw() {
        validatePending();
        this.status = BidStatus.WITHDRAWN;
    }

    public void accept() {
        validatePending();
        this.status = BidStatus.ACCEPTED;
    }

    /** 다른 견적이 채택되거나 요청이 취소될 때 — 대기 중인 견적만 미채택 처리 */
    public void rejectIfPending() {
        if (status == BidStatus.PENDING) this.status = BidStatus.REJECTED;
    }

    /** 대화(메시지)를 계속할 수 있는 상태인지 */
    public boolean isConversationOpen() {
        return (status == BidStatus.PENDING || status == BidStatus.ACCEPTED) && !request.isClosed();
    }
}
