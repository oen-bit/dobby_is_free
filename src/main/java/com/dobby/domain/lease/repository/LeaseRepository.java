package com.dobby.domain.lease.repository;

import com.dobby.domain.lease.entity.Lease;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LeaseRepository extends JpaRepository<Lease, Long> {

    /** 내가 집주인이거나 세입자인 계약 전체 (집주인 PC 대시보드의 다중 호실 목록) */
    @Query("""
            select l from Lease l
            left join fetch l.landlord
            left join fetch l.tenant
            where l.landlord.id = :userId or l.tenant.id = :userId
            order by l.createdAt desc
            """)
    List<Lease> findAllByParticipant(@Param("userId") Long userId);

    Optional<Lease> findByInviteCode(String inviteCode);

    boolean existsByInviteCode(String inviteCode);
}
