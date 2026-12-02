package com.dobby.domain.repair.service;

import com.dobby.domain.repair.dto.ServiceAreaRequest;
import com.dobby.domain.repair.dto.ServiceAreaResponse;
import com.dobby.domain.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairCompanyService {

    private final RepairUserReader userReader;

    @Transactional
    public ServiceAreaResponse updateServiceArea(Long companyId, ServiceAreaRequest req) {
        User company = userReader.getRepairBusiness(companyId);
        company.updateServiceArea(req.address(), req.latitude(), req.longitude(), req.radiusKm());
        return ServiceAreaResponse.of(company);
    }

    public ServiceAreaResponse getServiceArea(Long companyId) {
        return ServiceAreaResponse.of(userReader.getRepairBusiness(companyId));
    }
}
