package com.dobby.domain.community.dto;

import com.dobby.domain.user.User;
import com.dobby.domain.user.UserType;

/** 글쓴이 표시 정보. 연락처 등은 노출하지 않음 */
public record Author(Long id, String name, UserType userType, String userTypeName) {
    public static Author of(User u) {
        return new Author(u.getId(), u.getDisplayName(), u.getUserType(), u.getUserType().getDescription());
    }
}
