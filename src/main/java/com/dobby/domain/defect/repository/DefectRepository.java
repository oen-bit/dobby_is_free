package com.dobby.domain.defect.repository;

import com.dobby.domain.defect.entity.Defect;
import com.dobby.domain.defect.entity.DefectPhase;
import com.dobby.domain.defect.entity.DefectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DefectRepository extends JpaRepository<Defect, Long> {

    @Query("""
            select d from Defect d
            join fetch d.reporter
            where d.lease.id = :leaseId
              and d.deleted = false
              and (:phase is null or d.phase = :phase)
              and (:status is null or d.status = :status)
            order by d.createdAt asc
            """)
    List<Defect> findByLease(@Param("leaseId") Long leaseId,
                             @Param("phase") DefectPhase phase,
                             @Param("status") DefectStatus status);

    @Query("select d from Defect d where d.id = :id and d.deleted = false")
    Optional<Defect> findActiveById(@Param("id") Long id);

    /** 일괄 동의 대상: 상대방(작성자)이 올린 확인 대기 기록 */
    @Query("""
            select d from Defect d
            where d.lease.id = :leaseId
              and d.deleted = false
              and d.status = com.dobby.domain.defect.entity.DefectStatus.PENDING
              and d.reporter.id <> :viewerId
              and (:phase is null or d.phase = :phase)
            """)
    List<Defect> findPendingForCounterpart(@Param("leaseId") Long leaseId,
                                           @Param("viewerId") Long viewerId,
                                           @Param("phase") DefectPhase phase);
}
