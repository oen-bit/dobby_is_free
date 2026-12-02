package com.dobby.domain.repair.controller;

import com.dobby.domain.repair.dto.ServiceAreaRequest;
import com.dobby.domain.repair.dto.ServiceAreaResponse;
import com.dobby.domain.repair.service.RepairCompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** 수리업체 활동 지역 설정 (이 위치·반경 기준으로 주변 요청이 보인다) */
@RestController
@RequestMapping("/api/v1/repair-companies/me/service-area")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REPAIR')")
public class RepairCompanyController {

    private final RepairCompanyService companyService;

    @GetMapping
    public ServiceAreaResponse get(@AuthenticationPrincipal Long userId) {
        return companyService.getServiceArea(userId);
    }

    @PutMapping
    public ServiceAreaResponse update(@AuthenticationPrincipal Long userId,
                                      @Valid @RequestBody ServiceAreaRequest req) {
        return companyService.updateServiceArea(userId, req);
    }
}
