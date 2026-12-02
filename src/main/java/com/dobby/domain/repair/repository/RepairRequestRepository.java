package com.dobby.domain.repair.repository;

import com.dobby.domain.repair.entity.RepairCategory;
import com.dobby.domain.repair.entity.RepairRequest;
import com.dobby.domain.repair.entity.RepairRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    List<RepairRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);

    /**
     * 위경도 사각형 안의 요청 1차 조회. 정확한 반경 필터는 서비스에서 Haversine으로 한다.
     * category 가 null 이면 전체 카테고리.
     */
    @Query("""
            select r from RepairRequest r
            where r.status = :status
              and r.latitude between :minLat and :maxLat
              and r.longitude between :minLng and :maxLng
              and (:category is null or r.category = :category)
            order by r.createdAt desc
            """)
    List<RepairRequest> findInBoundingBox(@Param("status") RepairRequestStatus status,
                                          @Param("minLat") double minLat,
                                          @Param("maxLat") double maxLat,
                                          @Param("minLng") double minLng,
                                          @Param("maxLng") double maxLng,
                                          @Param("category") RepairCategory category);
}
