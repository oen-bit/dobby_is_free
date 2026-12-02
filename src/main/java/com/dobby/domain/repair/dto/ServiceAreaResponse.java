package com.dobby.domain.repair.dto;

import com.dobby.domain.user.User;

public record ServiceAreaResponse(String address, Double latitude, Double longitude, Integer radiusKm) {
    public static ServiceAreaResponse of(User u) {
        return new ServiceAreaResponse(u.getServiceAddress(), u.getServiceLatitude(),
                u.getServiceLongitude(), u.getServiceRadiusKm());
    }
}
