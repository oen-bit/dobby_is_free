package com.dobby.domain.defect.service;

import com.dobby.domain.defect.dto.*;
import com.dobby.domain.defect.entity.ConsentDecision;
import com.dobby.domain.defect.entity.Defect;
import com.dobby.domain.defect.entity.DefectPhase;
import com.dobby.domain.defect.entity.DefectStatus;
import com.dobby.domain.defect.event.DefectEvents;
import com.dobby.domain.defect.repository.DefectRepository;
import com.dobby.domain.file.entity.StoredFile;
import com.dobby.domain.file.service.FileService;
import com.dobby.domain.lease.entity.Lease;
import com.dobby.domain.lease.service.LeaseService;
import com.dobby.domain.user.User;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DefectService {

    private final DefectRepository defectRepository;
    private final LeaseService leaseService;
    private final FileService fileService;
    private final ApplicationEventPublisher eventPublisher;

    // ===== 작성자 =====

    @Transactional
    public DefectResponse create(Long userId, Long leaseId, DefectRequest req) {
        Lease lease = leaseService.getParticipatingLease(userId, leaseId);
        lease.validateNotEnded();
        User reporter = userOf(lease, userId);

        Defect defect = defectRepository.save(Defect.builder()
                .lease(lease)
                .reporter(reporter)
                .phase(req.phase())
                .area(req.area())
                .title(req.title())
                .description(req.description())
                .takenAt(req.takenAt())
                .photoFiles(photos(userId, req.photoFileIds()))
                .build());

        notifyCounterpart(defect, lease, userId);
        return DefectResponse.of(defect, userId);
    }

    @Transactional
    public DefectResponse update(Long userId, Long defectId, DefectRequest req) {
        Defect defect = findOwnDefect(userId, defectId);
        defect.update(req.phase(), req.area(), req.title(), req.description(), req.takenAt(),
                photos(userId, req.photoFileIds()));
        notifyCounterpart(defect, defect.getLease(), userId);
        return DefectResponse.of(defect, userId);
    }

    @Transactional
    public void delete(Long userId, Long defectId) {
        findOwnDefect(userId, defectId).delete();
    }

    // ===== 조회 =====

    public List<DefectResponse> getByLease(Long userId, Long leaseId, DefectPhase phase, DefectStatus status) {
        leaseService.getParticipatingLease(userId, leaseId);
        return defectRepository.findByLease(leaseId, phase, status).stream()
                .map(d -> DefectResponse.of(d, userId))
                .toList();
    }

    public DefectSummaryResponse getSummary(Long userId, Long leaseId, DefectPhase phase) {
        leaseService.getParticipatingLease(userId, leaseId);
        List<Defect> defects = defectRepository.findByLease(leaseId, phase, null);
        Map<DefectStatus, Long> counts = defects.stream()
                .collect(Collectors.groupingBy(Defect::getStatus, Collectors.counting()));
        long waitingMine = defects.stream()
                .filter(d -> !d.isReportedBy(userId) && d.getStatus() == DefectStatus.PENDING)
                .count();
        return new DefectSummaryResponse(leaseId, defects.size(),
                counts.getOrDefault(DefectStatus.PENDING, 0L),
                counts.getOrDefault(DefectStatus.AGREED, 0L),
                counts.getOrDefault(DefectStatus.DISPUTED, 0L),
                waitingMine);
    }

    public DefectResponse getDetail(Long userId, Long defectId) {
        return DefectResponse.of(findParticipatingDefect(userId, defectId), userId);
    }

    public VerifyResponse verify(Long userId, Long defectId) {
        Defect d = findParticipatingDefect(userId, defectId);
        return new VerifyResponse(d.getId(), d.getStatus() == DefectStatus.AGREED,
                d.isIntactSinceAgreement(), d.getContentHash(), d.getAgreedAt());
    }

    // ===== 상대방 (상호 동의) =====

    @Transactional
    public DefectResponse agree(Long userId, Long defectId, String comment) {
        Defect defect = findDefectForDecision(userId, defectId);
        defect.agree(userOf(defect.getLease(), userId), comment);
        publishDecided(defect, ConsentDecision.AGREE);
        return DefectResponse.of(defect, userId);
    }

    @Transactional
    public DefectResponse dispute(Long userId, Long defectId, String comment) {
        Defect defect = findDefectForDecision(userId, defectId);
        defect.dispute(userOf(defect.getLease(), userId), comment);
        publishDecided(defect, ConsentDecision.DISPUTE);
        return DefectResponse.of(defect, userId);
    }

    /** 상대방이 올린 확인 대기 기록을 한 번에 동의 (예: 입주 체크리스트 전체 확인). 처리 건수 반환 */
    @Transactional
    public int agreeAll(Long userId, Long leaseId, DefectPhase phase) {
        Lease lease = leaseService.getParticipatingLease(userId, leaseId);
        User me = userOf(lease, userId);
        List<Defect> targets = defectRepository.findPendingForCounterpart(leaseId, userId, phase);
        targets.forEach(d -> {
            d.agree(me, "일괄 동의");
            publishDecided(d, ConsentDecision.AGREE);
        });
        return targets.size();
    }

    // ===== 내부 =====

    private Defect findParticipatingDefect(Long userId, Long defectId) {
        Defect defect = defectRepository.findActiveById(defectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DEFECT_NOT_FOUND));
        if (!defect.getLease().isParticipant(userId)) throw new BusinessException(ErrorCode.NOT_LEASE_PARTICIPANT);
        return defect;
    }

    private Defect findOwnDefect(Long userId, Long defectId) {
        Defect defect = findParticipatingDefect(userId, defectId);
        if (!defect.isReportedBy(userId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return defect;
    }

    private Defect findDefectForDecision(Long userId, Long defectId) {
        Defect defect = findParticipatingDefect(userId, defectId);
        if (defect.isReportedBy(userId)) throw new BusinessException(ErrorCode.CANNOT_CONSENT_OWN);
        return defect;
    }

    /** 계약에 연결된 User 엔티티 (추가 조회 없이) */
    private static User userOf(Lease lease, Long userId) {
        User landlord = lease.getLandlord();
        return landlord != null && landlord.getId().equals(userId) ? landlord : lease.getTenant();
    }

    /** 요청한 순서를 유지한 채 본인 업로드 사진만 허용 */
    private List<StoredFile> photos(Long userId, List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) return List.of();
        Map<Long, StoredFile> byId = fileService.getOwnedFiles(userId, fileIds).stream()
                .collect(Collectors.toMap(StoredFile::getId, Function.identity()));
        return fileIds.stream().distinct().map(byId::get).toList();
    }

    private void notifyCounterpart(Defect defect, Lease lease, Long userId) {
        lease.counterpartOf(userId).ifPresent(c -> eventPublisher.publishEvent(
                new DefectEvents.DefectRecorded(defect.getId(), lease.getId(), c.getId())));
    }

    private void publishDecided(Defect defect, ConsentDecision decision) {
        eventPublisher.publishEvent(new DefectEvents.DefectDecided(
                defect.getId(), defect.getLease().getId(), defect.getReporter().getId(), decision));
    }
}
