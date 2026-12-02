package com.dobby.domain.lease.service;

import com.dobby.domain.lease.dto.JoinLeaseRequest;
import com.dobby.domain.lease.dto.LeaseRequest;
import com.dobby.domain.lease.dto.LeaseResponse;
import com.dobby.domain.lease.entity.Lease;
import com.dobby.domain.lease.entity.LeaseRole;
import com.dobby.domain.lease.repository.LeaseRepository;
import com.dobby.domain.user.User;
import com.dobby.domain.user.UserRepository;
import com.dobby.domain.user.UserType;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaseService {

    /** 헷갈리는 문자(0/O, 1/I/L) 제외 */
    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final LeaseRepository leaseRepository;
    private final UserRepository userRepository;

    /** 집주인 또는 세입자가 계약 등록 → 상대방에게 줄 초대 코드 발급 */
    @Transactional
    public LeaseResponse create(Long userId, LeaseRequest req) {
        User creator = getUser(userId);
        Lease lease = Lease.builder()
                .creator(creator)
                .creatorRole(roleByUserType(creator))
                .houseName(req.houseName())
                .address(req.address())
                .addressDetail(req.addressDetail())
                .deposit(req.deposit())
                .monthlyRent(req.monthlyRent())
                .maintenanceFee(req.maintenanceFee())
                .rentDueDay(req.rentDueDay())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .inviteCode(newInviteCode())
                .build();
        return LeaseResponse.of(leaseRepository.save(lease), userId);
    }

    /** 초대 코드로 계약에 연결 */
    @Transactional
    public LeaseResponse join(Long userId, JoinLeaseRequest req) {
        User user = getUser(userId);
        Lease lease = leaseRepository.findByInviteCode(req.inviteCode().toUpperCase())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INVITE_CODE));
        lease.join(user, roleByUserType(user));
        return LeaseResponse.of(lease, userId);
    }

    public List<LeaseResponse> getMyLeases(Long userId) {
        return leaseRepository.findAllByParticipant(userId).stream()
                .map(l -> LeaseResponse.of(l, userId))
                .toList();
    }

    public LeaseResponse getDetail(Long userId, Long leaseId) {
        return LeaseResponse.of(getParticipatingLease(userId, leaseId), userId);
    }

    @Transactional
    public LeaseResponse update(Long userId, Long leaseId, LeaseRequest req) {
        Lease lease = getParticipatingLease(userId, leaseId);
        lease.update(req.houseName(), req.address(), req.addressDetail(), req.deposit(), req.monthlyRent(),
                req.maintenanceFee(), req.rentDueDay(), req.startDate(), req.endDate());
        return LeaseResponse.of(lease, userId);
    }

    @Transactional
    public LeaseResponse regenerateInviteCode(Long userId, Long leaseId) {
        Lease lease = getParticipatingLease(userId, leaseId);
        lease.regenerateInviteCode(newInviteCode());
        return LeaseResponse.of(lease, userId);
    }

    /** 계약 종료 (퇴거 완료). 종료 후에도 하자 기록은 증빙으로 계속 조회 가능 */
    @Transactional
    public void end(Long userId, Long leaseId) {
        getParticipatingLease(userId, leaseId).end();
    }

    /** 다른 기능(하자 아카이빙 등)에서 계약 당사자 확인용 */
    public Lease getParticipatingLease(Long userId, Long leaseId) {
        Lease lease = leaseRepository.findById(leaseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.LEASE_NOT_FOUND));
        if (!lease.isParticipant(userId)) throw new BusinessException(ErrorCode.NOT_LEASE_PARTICIPANT);
        return lease;
    }

    // ===== 내부 =====

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private static LeaseRole roleByUserType(User user) {
        if (user.getUserType() == UserType.LANDLORD) return LeaseRole.LANDLORD;
        if (user.getUserType() == UserType.INDIVIDUAL) return LeaseRole.TENANT;
        throw new BusinessException(ErrorCode.FORBIDDEN); // 기업 회원은 계약 당사자가 될 수 없음
    }

    private String newInviteCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            String code = sb.toString();
            if (!leaseRepository.existsByInviteCode(code)) return code;
        }
        throw new IllegalStateException("초대 코드 생성 실패");
    }
}
