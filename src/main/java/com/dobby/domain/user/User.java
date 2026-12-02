package com.dobby.domain.user;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users") // H2/MySQL 예약어(user) 충돌 방지를 위해 users 사용
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, length = 20)
    private UserType userType;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(length = 20)
    private String phone;

    // --- 기업 회원(BUSINESS) 전용 필드 (개인 회원은 NULL 허용) ---
    @Column(name = "business_number", unique = true, length = 20)
    private String businessNumber;

    @Column(name = "company_name", length = 100)
    private String companyName;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_sector", length = 30)
    private BusinessSector businessSector;

    // --- 수리업체(REPAIR) 활동 지역: 이 반경 안의 수리 요청만 조회/입찰 가능 ---
    @Column(name = "service_address", length = 200)
    private String serviceAddress;

    @Column(name = "service_latitude")
    private Double serviceLatitude;

    @Column(name = "service_longitude")
    private Double serviceLongitude;

    @Column(name = "service_radius_km")
    private Integer serviceRadiusKm;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public boolean isRepairBusiness() {
        return userType == UserType.BUSINESS && businessSector == BusinessSector.REPAIR;
    }

    public boolean hasServiceArea() {
        return serviceLatitude != null && serviceLongitude != null && serviceRadiusKm != null;
    }

    public void updateServiceArea(String address, double latitude, double longitude, int radiusKm) {
        this.serviceAddress = address;
        this.serviceLatitude = latitude;
        this.serviceLongitude = longitude;
        this.serviceRadiusKm = radiusKm;
    }

    /** 화면에 노출할 이름: 업체면 상호명, 아니면 이름 */
    public String getDisplayName() {
        return companyName != null ? companyName : name;
    }
}
