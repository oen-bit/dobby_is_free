package com.dobby.domain.repair.controller;

import com.dobby.domain.repair.dto.*;
import com.dobby.domain.repair.entity.RepairCategory;
import com.dobby.domain.repair.service.RepairBidService;
import com.dobby.domain.repair.service.RepairRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/repair-requests")
@RequiredArgsConstructor
public class RepairRequestController {

    private final RepairRequestService requestService;
    private final RepairBidService bidService;

    // ----- 세입자 -----

    /** 하자 수리 요청 등록 (= 주변 업체에게 견적 요청) */
    @PostMapping
    @PreAuthorize("hasRole('INDIVIDUAL')")
    public ResponseEntity<RepairRequestResponse> create(@AuthenticationPrincipal Long userId,
                                                        @Valid @RequestBody RepairRequestCreateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.create(userId, req));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('INDIVIDUAL')")
    public List<RepairRequestResponse> myRequests(@AuthenticationPrincipal Long userId) {
        return requestService.getMyRequests(userId);
    }

    /** 내 요청에 들어온 견적 목록 (낮은 가격순) */
    @GetMapping("/{requestId}/bids")
    @PreAuthorize("hasRole('INDIVIDUAL')")
    public List<BidResponse> bids(@AuthenticationPrincipal Long userId, @PathVariable Long requestId) {
        return bidService.getBidsForRequest(userId, requestId);
    }

    @PatchMapping("/{requestId}/cancel")
    @PreAuthorize("hasRole('INDIVIDUAL')")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal Long userId, @PathVariable Long requestId) {
        requestService.cancel(userId, requestId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{requestId}/complete")
    @PreAuthorize("hasRole('INDIVIDUAL')")
    public ResponseEntity<Void> complete(@AuthenticationPrincipal Long userId, @PathVariable Long requestId) {
        requestService.complete(userId, requestId);
        return ResponseEntity.noContent().build();
    }

    // ----- 공통 (권한은 서비스에서 판단) -----

    @GetMapping("/{requestId}")
    public RepairRequestResponse detail(@AuthenticationPrincipal Long userId, @PathVariable Long requestId) {
        return requestService.getDetail(userId, requestId);
    }

    // ----- 수리업체 -----

    /** 내 활동 반경 안의 견적 요청 목록. sort=distance 면 가까운 순, 기본은 최신순 */
    @GetMapping("/nearby")
    @PreAuthorize("hasRole('REPAIR')")
    public List<NearbyRepairRequestResponse> nearby(@AuthenticationPrincipal Long userId,
                                                    @RequestParam(required = false) RepairCategory category,
                                                    @RequestParam(defaultValue = "latest") String sort) {
        return requestService.getNearby(userId, category, sort);
    }

    /** 견적 제출 */
    @PostMapping("/{requestId}/bids")
    @PreAuthorize("hasRole('REPAIR')")
    public ResponseEntity<BidResponse> submitBid(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long requestId,
                                                 @Valid @RequestBody BidRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bidService.submit(userId, requestId, req));
    }

    /** 채택된 업체가 수리 시작 처리 */
    @PatchMapping("/{requestId}/start")
    @PreAuthorize("hasRole('REPAIR')")
    public ResponseEntity<Void> start(@AuthenticationPrincipal Long userId, @PathVariable Long requestId) {
        requestService.startWork(userId, requestId);
        return ResponseEntity.noContent().build();
    }
}
