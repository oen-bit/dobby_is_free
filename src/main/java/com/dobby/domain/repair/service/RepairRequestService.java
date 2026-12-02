package com.dobby.domain.repair.service;

import com.dobby.domain.defect.repository.DefectRepository;
import com.dobby.domain.repair.dto.NearbyRepairRequestResponse;
import com.dobby.domain.repair.dto.RepairRequestCreateRequest;
import com.dobby.domain.repair.dto.RepairRequestResponse;
import com.dobby.domain.repair.entity.RepairBid;
import com.dobby.domain.repair.entity.RepairCategory;
import com.dobby.domain.repair.entity.RepairRequest;
import com.dobby.domain.repair.entity.RepairRequestStatus;
import com.dobby.domain.repair.event.RepairEvents;
import com.dobby.domain.repair.repository.RepairBidRepository;
import com.dobby.domain.repair.repository.RepairRequestRepository;
import com.dobby.domain.user.User;
import com.dobby.domain.user.UserType;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import com.dobby.global.util.GeoUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairRequestService {

    private final RepairRequestRepository requestRepository;
    private final RepairBidRepository bidRepository;
    private final RepairUserReader userReader;
    private final DefectRepository defectRepository;
    private final ApplicationEventPublisher eventPublisher;

    // ===== 세입자 =====

    @Transactional
    public RepairRequestResponse create(Long userId, RepairRequestCreateRequest req) {
        User requester = userReader.get(userId);
        if (requester.getUserType() != UserType.INDIVIDUAL) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        // 하자 기록과 연결하는 경우: 내가 당사자인 계약의 기록이어야 함
        if (req.defectId() != null) {
            boolean linkable = defectRepository.findActiveById(req.defectId())
                    .map(d -> d.getLease().isParticipant(userId))
                    .orElse(false);
            if (!linkable) throw new BusinessException(ErrorCode.DEFECT_NOT_FOUND);
        }

        RepairRequest request = RepairRequest.builder()
                .requester(requester)
                .defectId(req.defectId())
                .title(req.title())
                .description(req.description())
                .category(req.category())
                .regionName(req.regionName())
                .addressDetail(req.addressDetail())
                .latitude(req.latitude())
                .longitude(req.longitude())
                .preferredDate(req.preferredDate())
                .budgetMax(req.budgetMax())
                .imageUrls(req.imageUrls())
                .build();
        requestRepository.save(request);

        eventPublisher.publishEvent(new RepairEvents.RepairRequestCreated(
                request.getId(), request.getLatitude(), request.getLongitude()));

        return RepairRequestResponse.of(request, true, 0);
    }

    public List<RepairRequestResponse> getMyRequests(Long userId) {
        List<RepairRequest> requests = requestRepository.findByRequesterIdOrderByCreatedAtDesc(userId);
        Map<Long, Long> counts = countBids(requests);
        return requests.stream()
                .map(r -> RepairRequestResponse.of(r, true, counts.getOrDefault(r.getId(), 0L)))
                .toList();
    }

    /**
     * 상세 조회 권한
     *  - 요청자 본인: 전체 공개
     *  - 채택된 업체: 전체 공개 (상세 주소 포함)
     *  - 견적을 낸 업체 / 활동 반경 안의 수리업체(OPEN 상태일 때): 상세 주소 제외
     */
    public RepairRequestResponse getDetail(Long userId, Long requestId) {
        RepairRequest r = findRequest(requestId);
        long bidCount = countBids(List.of(r)).getOrDefault(r.getId(), 0L);

        if (r.isOwnedBy(userId)) {
            return RepairRequestResponse.of(r, true, bidCount);
        }

        User viewer = userReader.getRepairBusiness(userId);
        Optional<RepairBid> myBid = bidRepository.findByRequestIdAndCompanyId(requestId, userId);

        boolean isAcceptedCompany = myBid.map(b -> b.getId().equals(r.getAcceptedBidId())).orElse(false);
        if (isAcceptedCompany) {
            return RepairRequestResponse.of(r, true, bidCount);
        }
        if (myBid.isPresent() || (r.isOpen() && isInServiceArea(viewer, r))) {
            return RepairRequestResponse.of(r, false, bidCount);
        }
        throw new BusinessException(ErrorCode.FORBIDDEN);
    }

    @Transactional
    public void cancel(Long userId, Long requestId) {
        RepairRequest r = findOwnedRequest(userId, requestId);
        r.cancel();
        bidRepository.findAllByRequestIdWithCompany(requestId).forEach(RepairBid::rejectIfPending);
    }

    /** 세입자: 수리 완료 확인 */
    @Transactional
    public void complete(Long userId, Long requestId) {
        findOwnedRequest(userId, requestId).complete();
    }

    // ===== 수리업체 =====

    /** 채택된 업체: 수리 시작 */
    @Transactional
    public void startWork(Long companyId, Long requestId) {
        RepairRequest r = findRequest(requestId);
        boolean accepted = r.getAcceptedBidId() != null && bidRepository.findById(r.getAcceptedBidId())
                .map(b -> b.isOwnedBy(companyId))
                .orElse(false);
        if (!accepted) throw new BusinessException(ErrorCode.FORBIDDEN);
        r.startWork();
    }

    /**
     * 활동 반경 안의 '견적 받는 중' 요청 목록.
     * @param sort "distance"(가까운 순) | 그 외(최신순)
     */
    public List<NearbyRepairRequestResponse> getNearby(Long companyId, RepairCategory category, String sort) {
        User company = userReader.getRepairBusiness(companyId);
        if (!company.hasServiceArea()) throw new BusinessException(ErrorCode.SERVICE_AREA_NOT_SET);

        double lat = company.getServiceLatitude();
        double lng = company.getServiceLongitude();
        int radius = company.getServiceRadiusKm();
        double[] box = GeoUtils.boundingBox(lat, lng, radius);

        // 1차: 사각형 필터(DB) → 2차: 실제 반경 필터(Haversine)
        record Candidate(RepairRequest request, double distanceKm) {}
        List<Candidate> candidates = requestRepository
                .findInBoundingBox(RepairRequestStatus.OPEN, box[0], box[1], box[2], box[3], category)
                .stream()
                .map(r -> new Candidate(r, GeoUtils.distanceKm(lat, lng, r.getLatitude(), r.getLongitude())))
                .filter(c -> c.distanceKm() <= radius)
                .collect(Collectors.toCollection(ArrayList::new));

        if ("distance".equalsIgnoreCase(sort)) {
            candidates.sort(Comparator.comparingDouble(Candidate::distanceKm));
        }
        if (candidates.isEmpty()) return List.of();

        List<RepairRequest> requests = candidates.stream().map(Candidate::request).toList();
        List<Long> ids = requests.stream().map(RepairRequest::getId).toList();
        Map<Long, Long> counts = countBids(requests);
        Set<Long> alreadyBid = new HashSet<>(bidRepository.findBidRequestIds(companyId, ids));

        return candidates.stream()
                .map(c -> NearbyRepairRequestResponse.of(
                        c.request(),
                        GeoUtils.round1(c.distanceKm()),
                        counts.getOrDefault(c.request().getId(), 0L),
                        alreadyBid.contains(c.request().getId())))
                .toList();
    }

    // ===== 내부 =====

    public RepairRequest findRequest(Long requestId) {
        return requestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REPAIR_REQUEST_NOT_FOUND));
    }

    public RepairRequest findOwnedRequest(Long userId, Long requestId) {
        RepairRequest r = findRequest(requestId);
        if (!r.isOwnedBy(userId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return r;
    }

    static boolean isInServiceArea(User company, RepairRequest r) {
        if (!company.hasServiceArea()) return false;
        double d = GeoUtils.distanceKm(company.getServiceLatitude(), company.getServiceLongitude(),
                r.getLatitude(), r.getLongitude());
        return d <= company.getServiceRadiusKm();
    }

    private Map<Long, Long> countBids(List<RepairRequest> requests) {
        if (requests.isEmpty()) return Map.of();
        List<Long> ids = requests.stream().map(RepairRequest::getId).toList();
        return bidRepository.countActiveBidsByRequestIds(ids).stream()
                .collect(Collectors.toMap(RepairBidRepository.BidCount::getRequestId,
                                          RepairBidRepository.BidCount::getBidCount));
    }
}
