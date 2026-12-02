package com.dobby.global.util;

/**
 * 위·경도 거리 계산 유틸.
 * DB 함수(ST_Distance_Sphere 등)에 의존하지 않아 MySQL/H2 테스트 모두에서 동작한다.
 * 1) 위경도 사각형(bounding box)으로 DB에서 1차 필터 → 2) Haversine으로 정확한 거리 2차 필터
 */
public final class GeoUtils {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double KM_PER_LAT_DEGREE = 111.32;

    private GeoUtils() {}

    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** 중심점에서 radiusKm 를 덮는 사각형 [minLat, maxLat, minLng, maxLng] */
    public static double[] boundingBox(double lat, double lng, double radiusKm) {
        double dLat = radiusKm / KM_PER_LAT_DEGREE;
        double dLng = radiusKm / (KM_PER_LAT_DEGREE * Math.cos(Math.toRadians(lat)));
        return new double[]{lat - dLat, lat + dLat, lng - dLng, lng + dLng};
    }

    /** 소수 첫째 자리까지 반올림 (예: 1.234 → 1.2km) */
    public static double round1(double km) {
        return Math.round(km * 10) / 10.0;
    }
}
