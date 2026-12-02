package com.dobby.domain.repair.entity;

import com.dobby.domain.user.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 견적 1건 = 대화방 1개. 세입자와 해당 업체가 견적을 두고 앱 안에서 문의·조율한다.
 * (전화번호는 채택 후에만 공개되므로, 그 전까지의 연락은 이 메시지로 한다)
 */
@Entity
@Table(name = "repair_messages", indexes = @Index(name = "idx_message_bid", columnList = "bid_id, message_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bid_id", nullable = false)
    private RepairBid bid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public RepairMessage(RepairBid bid, User sender, String content) {
        this.bid = bid;
        this.sender = sender;
        this.content = content;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
