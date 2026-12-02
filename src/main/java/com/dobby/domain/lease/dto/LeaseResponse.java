package com.dobby.domain.lease.dto;

import com.dobby.domain.lease.entity.Lease;
import com.dobby.domain.lease.entity.LeaseRole;
import com.dobby.domain.lease.entity.LeaseStatus;
import com.dobby.domain.user.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record LeaseResponse(
        Long id,
        LeaseRole myRole,
        String houseName,
        String address,
        String addressDetail,
        Long deposit,
        Integer monthlyRent,
        Integer maintenanceFee,
        Integer rentDueDay,
        LocalDate startDate,
        LocalDate endDate,
        long daysUntilEnd,
        LeaseStatus status,
        String statusName,
        String inviteCode,
        Party landlord,
        Party tenant,
        LocalDateTime createdAt
) {
    /** 계약 당사자 정보 (연결 전이면 null) */
    public record Party(Long id, String name, String phone) {
        static Party of(User u) {
            return u == null ? null : new Party(u.getId(), u.getName(), u.getPhone());
        }
    }

    public static LeaseResponse of(Lease l, Long viewerId) {
        return new LeaseResponse(
                l.getId(),
                l.roleOf(viewerId),
                l.getHouseName(),
                l.getAddress(),
                l.getAddressDetail(),
                l.getDeposit(),
                l.getMonthlyRent(),
                l.getMaintenanceFee(),
                l.getRentDueDay(),
                l.getStartDate(),
                l.getEndDate(),
                ChronoUnit.DAYS.between(LocalDate.now(), l.getEndDate()),
                l.getStatus(),
                l.getStatus().getDescription(),
                l.getInviteCode(),
                Party.of(l.getLandlord()),
                Party.of(l.getTenant()),
                l.getCreatedAt()
        );
    }
}
