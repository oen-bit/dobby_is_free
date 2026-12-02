package com.dobby.domain.lease.entity;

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
import java.util.Optional;

/**
 * 임대차 계약 1건 (= 집주인 1명과 세입자 1명이 공유하는 집·호실).
 * 집주인과 세입자 중 누가 먼저 만들어도 되고, 만든 사람이 받은 초대 코드로 상대방이 연결한다.
 * 하자 기록·상호 동의는 모두 이 계약에 묶인다.
 *
 * 상태: WAITING(상대방 대기) → ACTIVE(양측 연결) → ENDED(종료)
 */
@Entity
@Table(name = "leases")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lease {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lease_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "landlord_id")
    private User landlord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private User tenant;

    /** 화면 표시용 이름 (예: "회기동 원룸 302호") */
    @Column(name = "house_name", nullable = false, length = 100)
    private String houseName;

    @Column(nullable = false, length = 200)
    private String address;

    @Column(name = "address_detail", length = 100)
    private String addressDetail;

    /** 보증금 (원) */
    private Long deposit;

    @Column(name = "monthly_rent")
    private Integer monthlyRent;

    @Column(name = "maintenance_fee")
    private Integer maintenanceFee;

    /** 월세 납부일 (1~31) */
    @Column(name = "rent_due_day")
    private Integer rentDueDay;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** 상대방 연결용 초대 코드. 연결되면 null 로 지워서 재사용 불가 */
    @Column(name = "invite_code", unique = true, length = 8)
    private String inviteCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaseStatus status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Builder
    private Lease(User creator, LeaseRole creatorRole, String houseName, String address, String addressDetail,
                  Long deposit, Integer monthlyRent, Integer maintenanceFee, Integer rentDueDay,
                  LocalDate startDate, LocalDate endDate, String inviteCode) {
        if (endDate.isBefore(startDate)) throw new BusinessException(ErrorCode.INVALID_LEASE_PERIOD);
        if (creatorRole == LeaseRole.LANDLORD) this.landlord = creator;
        else this.tenant = creator;
        this.houseName = houseName;
        this.address = address;
        this.addressDetail = addressDetail;
        this.deposit = deposit;
        this.monthlyRent = monthlyRent;
        this.maintenanceFee = maintenanceFee;
        this.rentDueDay = rentDueDay;
        this.startDate = startDate;
        this.endDate = endDate;
        this.inviteCode = inviteCode;
        this.status = LeaseStatus.WAITING;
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

    // ===== 조회 =====

    public boolean isParticipant(Long userId) {
        return (landlord != null && landlord.getId().equals(userId))
                || (tenant != null && tenant.getId().equals(userId));
    }

    public LeaseRole roleOf(Long userId) {
        if (landlord != null && landlord.getId().equals(userId)) return LeaseRole.LANDLORD;
        if (tenant != null && tenant.getId().equals(userId)) return LeaseRole.TENANT;
        throw new BusinessException(ErrorCode.NOT_LEASE_PARTICIPANT);
    }

    /** 상대방 (아직 연결 전이면 empty) */
    public Optional<User> counterpartOf(Long userId) {
        return Optional.ofNullable(roleOf(userId) == LeaseRole.LANDLORD ? tenant : landlord);
    }

    /** 비어 있는 쪽의 역할 */
    public LeaseRole missingRole() {
        return landlord == null ? LeaseRole.LANDLORD : LeaseRole.TENANT;
    }

    public boolean isEnded() {
        return status == LeaseStatus.ENDED;
    }

    public void validateNotEnded() {
        if (isEnded()) throw new BusinessException(ErrorCode.LEASE_ENDED);
    }

    // ===== 변경 =====

    /** 초대 코드로 상대방 연결 */
    public void join(User user, LeaseRole role) {
        validateNotEnded();
        if (status != LeaseStatus.WAITING) throw new BusinessException(ErrorCode.LEASE_ALREADY_JOINED);
        if (role != missingRole() || isParticipant(user.getId())) {
            throw new BusinessException(ErrorCode.INVALID_INVITE_CODE);
        }
        if (role == LeaseRole.LANDLORD) this.landlord = user;
        else this.tenant = user;
        this.status = LeaseStatus.ACTIVE;
        this.inviteCode = null;
    }

    public void regenerateInviteCode(String newCode) {
        if (status != LeaseStatus.WAITING) throw new BusinessException(ErrorCode.LEASE_ALREADY_JOINED);
        this.inviteCode = newCode;
    }

    /**
     * 계약 정보 수정은 상대방이 연결되기 전(WAITING)에만 가능.
     * 연결 후에 한쪽이 몰래 월세·기간을 바꾸는 것을 막기 위함.
     */
    public void update(String houseName, String address, String addressDetail, Long deposit,
                       Integer monthlyRent, Integer maintenanceFee, Integer rentDueDay,
                       LocalDate startDate, LocalDate endDate) {
        validateNotEnded();
        if (status != LeaseStatus.WAITING) throw new BusinessException(ErrorCode.LEASE_ALREADY_JOINED);
        if (endDate.isBefore(startDate)) throw new BusinessException(ErrorCode.INVALID_LEASE_PERIOD);
        this.houseName = houseName;
        this.address = address;
        this.addressDetail = addressDetail;
        this.deposit = deposit;
        this.monthlyRent = monthlyRent;
        this.maintenanceFee = maintenanceFee;
        this.rentDueDay = rentDueDay;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public void end() {
        validateNotEnded();
        this.status = LeaseStatus.ENDED;
        this.inviteCode = null;
    }
}
