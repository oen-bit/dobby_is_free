package com.dobby.domain.repair.repository;

import com.dobby.domain.repair.entity.RepairBid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RepairBidRepository extends JpaRepository<RepairBid, Long> {

    /** 세입자용: 요청에 달린 견적 목록 (업체 정보 함께 로딩, 낮은 가격순) */
    @Query("""
            select b from RepairBid b
            join fetch b.company
            where b.request.id = :requestId
            order by b.price asc, b.createdAt asc
            """)
    List<RepairBid> findAllByRequestIdWithCompany(@Param("requestId") Long requestId);

    Optional<RepairBid> findByRequestIdAndCompanyId(Long requestId, Long companyId);

    /** 업체용: 내가 낸 견적 목록 (요청 정보 함께 로딩) */
    @Query("""
            select b from RepairBid b
            join fetch b.request
            where b.company.id = :companyId
            order by b.createdAt desc
            """)
    List<RepairBid> findAllByCompanyIdWithRequest(@Param("companyId") Long companyId);

    /** 여러 요청의 견적 수를 한 번에 (N+1 방지) */
    @Query("""
            select b.request.id as requestId, count(b) as bidCount
            from RepairBid b
            where b.request.id in :requestIds
              and b.status in (com.dobby.domain.repair.entity.BidStatus.PENDING,
                               com.dobby.domain.repair.entity.BidStatus.ACCEPTED)
            group by b.request.id
            """)
    List<BidCount> countActiveBidsByRequestIds(@Param("requestIds") Collection<Long> requestIds);

    /** 이 업체가 이미 견적을 낸 요청 id 목록 */
    @Query("""
            select b.request.id from RepairBid b
            where b.company.id = :companyId
              and b.request.id in :requestIds
              and b.status <> com.dobby.domain.repair.entity.BidStatus.WITHDRAWN
            """)
    List<Long> findBidRequestIds(@Param("companyId") Long companyId,
                                 @Param("requestIds") Collection<Long> requestIds);

    interface BidCount {
        Long getRequestId();
        Long getBidCount();
    }
}
