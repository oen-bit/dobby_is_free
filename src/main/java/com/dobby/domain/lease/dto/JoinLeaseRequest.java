package com.dobby.domain.lease.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record JoinLeaseRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9]{8}$", message = "초대 코드는 8자리입니다.") String inviteCode
) {}
