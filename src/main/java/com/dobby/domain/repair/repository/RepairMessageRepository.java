package com.dobby.domain.repair.repository;

import com.dobby.domain.repair.entity.RepairMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairMessageRepository extends JpaRepository<RepairMessage, Long> {

    /**
     * afterId 이후의 메시지만 조회 (프론트에서 마지막으로 받은 id를 넘겨 폴링).
     * 처음 열 때는 afterId = 0.
     */
    @Query("""
            select m from RepairMessage m
            join fetch m.sender
            where m.bid.id = :bidId and m.id > :afterId
            order by m.id asc
            """)
    List<RepairMessage> findByBidIdAfter(@Param("bidId") Long bidId, @Param("afterId") Long afterId);
}
