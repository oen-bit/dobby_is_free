package com.dobby.domain.repair.service;

import com.dobby.domain.repair.dto.BidRequest;
import com.dobby.domain.repair.dto.BidResponse;
import com.dobby.domain.repair.dto.MyBidResponse;
import com.dobby.domain.repair.entity.RepairBid;
import com.dobby.domain.repair.entity.RepairRequest;
import com.dobby.domain.repair.event.RepairEvents;
import com.dobby.domain.repair.repository.RepairBidRepository;
import com.dobby.domain.user.User;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairBidService {

    private final RepairBidRepository bidRepository;
    private final RepairRequestService requestService;
    private final RepairUserReader userReader;
    private final ApplicationEventPublisher eventPublisher;

    // ===== 수리업체 =====

    /** 견적 제출. 철회했던 견적이 있으면 그 견적을 다시 살린다. */
    @Transactional
    public BidResponse submit(Long companyId, Long requestId, BidRequest req) {
        User company = userReader.getRepairBusiness(companyId);
        if (!company.hasServiceArea()) throw new BusinessException(ErrorCode.SERVICE_AREA_NOT_SET);

        RepairRequest request = requestService.findRequest(requestId);
        request.validateOpen();
        if (!RepairRequestService.isInServiceArea(company, request)) {
            throw new BusinessException(ErrorCode.OUT_OF_SERVICE_AREA);
        }

        Optional<RepairBid> existing = bidRepository.findByRequestIdAndCompanyId(requestId, companyId);
        RepairBid bid;
        if (existing.isPresent()) {
            bid = existing.get();
            bid.resubmit(req.price(), req.message(), req.estimatedDays(), req.availableDate());
        } else {
            bid = bidRepository.save(RepairBid.builder()
                    .request(request)
                    .company(company)
                    .price(req.price())
                    .message(req.message())
                    .estimatedDays(req.estimatedDays())
                    .availableDate(req.availableDate())
                    .build());
        }

        eventPublisher.publishEvent(new RepairEvents.BidSubmitted(
                requestId, bid.getId(), request.getRequester().getId()));
        return BidResponse.of(bid);
    }

    @Transactional
    public BidResponse update(Long companyId, Long bidId, BidRequest req) {
        RepairBid bid = findOwnedBid(companyId, bidId);
        bid.getRequest().validateOpen();
        bid.update(req.price(), req.message(), req.estimatedDays(), req.availableDate());
        return BidResponse.of(bid);
    }

    @Transactional
    public void withdraw(Long companyId, Long bidId) {
        findOwnedBid(companyId, bidId).withdraw();
    }

    public List<MyBidResponse> getMyBids(Long companyId) {
        return bidRepository.findAllByCompanyIdWithRequest(companyId).stream()
                .map(MyBidResponse::of)
                .toList();
    }

    // ===== 세입자 =====

    public List<BidResponse> getBidsForRequest(Long userId, Long requestId) {
        requestService.findOwnedRequest(userId, requestId);
        return bidRepository.findAllByRequestIdWithCompany(requestId).stream()
                .map(BidResponse::of)
                .toList();
    }

    /** 견적 채택: 요청은 MATCHED, 이 견적은 ACCEPTED, 나머지 대기 견적은 REJECTED */
    @Transactional
    public BidResponse accept(Long userId, Long bidId) {
        RepairBid bid = findBid(bidId);
        RepairRequest request = bid.getRequest();
        if (!request.isOwnedBy(userId)) throw new BusinessException(ErrorCode.FORBIDDEN);

        bid.accept();                 // PENDING 이 아니면 예외
        request.match(bid.getId());   // OPEN 이 아니면 예외 (+ @Version 으로 동시 채택 방지)

        bidRepository.findAllByRequestIdWithCompany(request.getId()).stream()
                .filter(other -> !other.getId().equals(bid.getId()))
                .forEach(RepairBid::rejectIfPending);

        eventPublisher.publishEvent(new RepairEvents.BidAccepted(
                request.getId(), bid.getId(), bid.getCompany().getId()));
        return BidResponse.of(bid);
    }

    // ===== 내부 =====

    public RepairBid findBid(Long bidId) {
        return bidRepository.findById(bidId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BID_NOT_FOUND));
    }

    private RepairBid findOwnedBid(Long companyId, Long bidId) {
        RepairBid bid = findBid(bidId);
        if (!bid.isOwnedBy(companyId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return bid;
    }
}
