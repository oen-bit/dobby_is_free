package com.dobby.domain.defect.entity;

import com.dobby.domain.user.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 상호 동의 이력 (수정·삭제 없는 기록 전용 테이블).
 * 누가, 언제, 몇 번째 버전(revision)의, 어떤 내용(contentHash)에 동의/이의했는지 남긴다.
 */
@Entity
@Table(name = "defect_consents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DefectConsent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "consent_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "defect_id", nullable = false)
    private Defect defect;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConsentDecision decision;

    @Column(length = 500)
    private String comment;

    /** 동의/이의 당시의 기록 버전과 내용 지문 */
    @Column(nullable = false)
    private int revision;

    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private LocalDateTime decidedAt;

    DefectConsent(Defect defect, User user, ConsentDecision decision, String comment) {
        this.defect = defect;
        this.user = user;
        this.decision = decision;
        this.comment = comment;
        this.revision = defect.getRevision();
        this.contentHash = defect.getContentHash();
        this.decidedAt = LocalDateTime.now();
    }
}
