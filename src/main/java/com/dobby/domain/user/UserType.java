package com.dobby.domain.user;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UserType {
    INDIVIDUAL("개인 임차인"),
    LANDLORD("임대인(집주인)"),
    BUSINESS("기업 회원");

    private final String description;
}
