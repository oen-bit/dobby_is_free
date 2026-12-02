package com.dobby.domain.defect.dto;

import com.dobby.domain.defect.entity.*;
import com.dobby.domain.lease.entity.LeaseRole;

import java.time.LocalDateTime;
import java.util.List;

public record DefectResponse(
        Long id,
        Long leaseId,
        DefectPhase phase,
        String phaseName,
        String area,
        String title,
        String description,
        LocalDateTime takenAt,
        LocalDateTime recordedAt,
        LocalDateTime updatedAt,
        Long reporterId,
        String reporterName,
        LeaseRole reporterRole,
        boolean mine,
        boolean canAgree,
        boolean canDispute,
        boolean editable,
        DefectStatus status,
        String statusName,
        int revision,
        String contentHash,
        LocalDateTime agreedAt,
        List<Photo> photos,
        List<Consent> consents
) {
    public record Photo(Long fileId, String url, String sha256) {}

    public record Consent(Long userId, String userName, ConsentDecision decision, String decisionName,
                          String comment, int revision, String contentHash, LocalDateTime decidedAt) {}

    public static DefectResponse of(Defect d, Long viewerId) {
        boolean mine = d.isReportedBy(viewerId);
        DefectStatus s = d.getStatus();
        return new DefectResponse(
                d.getId(),
                d.getLease().getId(),
                d.getPhase(),
                d.getPhase().getDescription(),
                d.getArea(),
                d.getTitle(),
                d.getDescription(),
                d.getTakenAt(),
                d.getCreatedAt(),
                d.getUpdatedAt(),
                d.getReporter().getId(),
                d.getReporter().getName(),
                d.getLease().roleOf(d.getReporter().getId()),
                mine,
                !mine && s != DefectStatus.AGREED,
                !mine && s == DefectStatus.PENDING,
                mine && s != DefectStatus.AGREED,
                s,
                s.getDescription(),
                d.getRevision(),
                d.getContentHash(),
                d.getAgreedAt(),
                d.getPhotos().stream()
                        .map(p -> new Photo(p.getFile().getId(), p.getFile().getUrl(), p.getFile().getSha256()))
                        .toList(),
                d.getConsents().stream()
                        .map(c -> new Consent(c.getUser().getId(), c.getUser().getName(), c.getDecision(),
                                c.getDecision().getDescription(), c.getComment(), c.getRevision(),
                                c.getContentHash(), c.getDecidedAt()))
                        .toList()
        );
    }
}
