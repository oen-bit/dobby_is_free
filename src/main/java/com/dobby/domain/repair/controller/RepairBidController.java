package com.dobby.domain.repair.controller;

import com.dobby.domain.repair.dto.*;
import com.dobby.domain.repair.service.RepairBidService;
import com.dobby.domain.repair.service.RepairMessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/bids")
@RequiredArgsConstructor
public class RepairBidController {

    private final RepairBidService bidService;
    private final RepairMessageService messageService;

    // ----- 수리업체 -----

    @GetMapping("/me")
    @PreAuthorize("hasRole('REPAIR')")
    public List<MyBidResponse> myBids(@AuthenticationPrincipal Long userId) {
        return bidService.getMyBids(userId);
    }

    @PatchMapping("/{bidId}")
    @PreAuthorize("hasRole('REPAIR')")
    public BidResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long bidId,
                              @Valid @RequestBody BidRequest req) {
        return bidService.update(userId, bidId, req);
    }

    @PatchMapping("/{bidId}/withdraw")
    @PreAuthorize("hasRole('REPAIR')")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Long userId, @PathVariable Long bidId) {
        bidService.withdraw(userId, bidId);
        return ResponseEntity.noContent().build();
    }

    // ----- 세입자 -----

    /** 견적 채택 → 업체 연락처 공개, 나머지 견적 자동 미채택 */
    @PostMapping("/{bidId}/accept")
    @PreAuthorize("hasRole('INDIVIDUAL')")
    public BidResponse accept(@AuthenticationPrincipal Long userId, @PathVariable Long bidId) {
        return bidService.accept(userId, bidId);
    }

    // ----- 메시지 (세입자 ↔ 업체, 권한은 서비스에서 판단) -----

    /** afterId: 마지막으로 받은 메시지 id (처음엔 생략) */
    @GetMapping("/{bidId}/messages")
    public List<MessageResponse> messages(@AuthenticationPrincipal Long userId, @PathVariable Long bidId,
                                          @RequestParam(required = false) Long afterId) {
        return messageService.getMessages(userId, bidId, afterId);
    }

    @PostMapping("/{bidId}/messages")
    public ResponseEntity<MessageResponse> send(@AuthenticationPrincipal Long userId, @PathVariable Long bidId,
                                                @Valid @RequestBody MessageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.send(userId, bidId, req.content()));
    }
}
