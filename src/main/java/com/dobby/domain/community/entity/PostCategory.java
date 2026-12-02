package com.dobby.domain.community.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PostCategory {
    FREE("자유"),
    QUESTION("질문"),
    TIP("꿀팁·정보"),
    REVIEW("집·업체 후기");

    private final String description;
}
