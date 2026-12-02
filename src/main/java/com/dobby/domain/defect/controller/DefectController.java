package com.dobby.domain.defect.controller;

import com.dobby.domain.defect.dto.*;
import com.dobby.domain.defect.entity.DefectPhase;
import com.dobby.domain.defect.entity.DefectStatus;
import com.dobby.domain.defect.service.DefectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 하자 아카이빙 + 상호 동의. 계약 당사자(세입자·집주인)만 사용 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('INDIVIDUAL', 'LANDLORD')")
public class DefectController {

    private final DefectService defectService;

    // ----- 계약 단위 -----

    @PostMapping("/leases/{leaseId}/defects")
    public ResponseEntity<DefectResponse> create(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId,
                                                 @Valid @RequestBody DefectRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(defectService.create(userId, leaseId, req));
    }

    /** 단계(phase)·상태(status)로 필터 가능. 예: ?phase=MOVE_IN&status=PENDING */
    @GetMapping("/leases/{leaseId}/defects")
    public List<DefectResponse> list(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId,
                                     @RequestParam(required = false) DefectPhase phase,
                                     @RequestParam(required = false) DefectStatus status) {
        return defectService.getByLease(userId, leaseId, phase, status);
    }

    @GetMapping("/leases/{leaseId}/defects/summary")
    public DefectSummaryResponse summary(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId,
                                         @RequestParam(required = false) DefectPhase phase) {
        return defectService.getSummary(userId, leaseId, phase);
    }

    /** 상대방이 올린 확인 대기 기록 일괄 동의 */
    @PostMapping("/leases/{leaseId}/defects/agree-all")
    public Map<String, Integer> agreeAll(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId,
                                         @RequestParam(required = false) DefectPhase phase) {
        return Map.of("agreedCount", defectService.agreeAll(userId, leaseId, phase));
    }

    // ----- 기록 단위 -----

    @GetMapping("/defects/{defectId}")
    public DefectResponse detail(@AuthenticationPrincipal Long userId, @PathVariable Long defectId) {
        return defectService.getDetail(userId, defectId);
    }

    @PutMapping("/defects/{defectId}")
    public DefectResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long defectId,
                                 @Valid @RequestBody DefectRequest req) {
        return defectService.update(userId, defectId, req);
    }

    @DeleteMapping("/defects/{defectId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long defectId) {
        defectService.delete(userId, defectId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/defects/{defectId}/agree")
    public DefectResponse agree(@AuthenticationPrincipal Long userId, @PathVariable Long defectId,
                                @Valid @RequestBody(required = false) ConsentRequest req) {
        return defectService.agree(userId, defectId, req == null ? null : req.comment());
    }

    @PostMapping("/defects/{defectId}/dispute")
    public DefectResponse dispute(@AuthenticationPrincipal Long userId, @PathVariable Long defectId,
                                  @Valid @RequestBody DisputeRequest req) {
        return defectService.dispute(userId, defectId, req.comment());
    }

    /** 동의 이후 내용·사진이 바뀌지 않았는지 검증 */
    @GetMapping("/defects/{defectId}/verify")
    public VerifyResponse verify(@AuthenticationPrincipal Long userId, @PathVariable Long defectId) {
        return defectService.verify(userId, defectId);
    }
}
