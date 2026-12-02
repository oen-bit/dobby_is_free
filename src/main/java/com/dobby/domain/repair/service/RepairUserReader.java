package com.dobby.domain.repair.service;

import com.dobby.domain.user.User;
import com.dobby.domain.user.UserRepository;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RepairUserReader {

    private final UserRepository userRepository;

    User get(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    /** JWT 권한과 별개로 DB 기준으로 한 번 더 확인 (업종 변경 등으로 토큰이 낡았을 수 있음) */
    User getRepairBusiness(Long userId) {
        User user = get(userId);
        if (!user.isRepairBusiness()) throw new BusinessException(ErrorCode.NOT_REPAIR_BUSINESS);
        return user;
    }
}
