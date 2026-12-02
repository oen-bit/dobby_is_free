package com.dobby.domain.lease.controller;

import com.dobby.domain.lease.dto.JoinLeaseRequest;
import com.dobby.domain.lease.dto.LeaseRequest;
import com.dobby.domain.lease.dto.LeaseResponse;
import com.dobby.domain.lease.service.LeaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 계약(집·호실). 세입자(INDIVIDUAL)와 집주인(LANDLORD)만 사용 */
@RestController
@RequestMapping("/api/v1/leases")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('INDIVIDUAL', 'LANDLORD')")
public class LeaseController {

    private final LeaseService leaseService;

    @PostMapping
    public ResponseEntity<LeaseResponse> create(@AuthenticationPrincipal Long userId,
                                                @Valid @RequestBody LeaseRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaseService.create(userId, req));
    }

    @PostMapping("/join")
    public LeaseResponse join(@AuthenticationPrincipal Long userId, @Valid @RequestBody JoinLeaseRequest req) {
        return leaseService.join(userId, req);
    }

    @GetMapping("/me")
    public List<LeaseResponse> myLeases(@AuthenticationPrincipal Long userId) {
        return leaseService.getMyLeases(userId);
    }

    @GetMapping("/{leaseId}")
    public LeaseResponse detail(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId) {
        return leaseService.getDetail(userId, leaseId);
    }

    @PutMapping("/{leaseId}")
    public LeaseResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId,
                                @Valid @RequestBody LeaseRequest req) {
        return leaseService.update(userId, leaseId, req);
    }

    @PostMapping("/{leaseId}/invite-code")
    public LeaseResponse regenerateInviteCode(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId) {
        return leaseService.regenerateInviteCode(userId, leaseId);
    }

    @PatchMapping("/{leaseId}/end")
    public ResponseEntity<Void> end(@AuthenticationPrincipal Long userId, @PathVariable Long leaseId) {
        leaseService.end(userId, leaseId);
        return ResponseEntity.noContent().build();
    }
}
