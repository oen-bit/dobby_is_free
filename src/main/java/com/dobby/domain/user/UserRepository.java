package com.dobby.domain.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // 로그인 시 이메일로 회원 조회
    Optional<User> findByEmail(String email);

    // 회원가입 시 이메일 중복 체크
    boolean existsByEmail(String email);

    // 기업 회원가입 시 사업자등록번호 중복 체크
    boolean existsByBusinessNumber(String businessNumber);
}