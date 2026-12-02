package com.dobby.domain.repair.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RepairCategory {
    LEAK("누수"),
    MOLD("곰팡이·결로"),
    PLUMBING("배관·수도·하수구"),
    ELECTRIC("전기·조명"),
    BOILER("보일러·난방"),
    DOOR_WINDOW("문·창호·도어락"),
    WALLPAPER_FLOOR("도배·장판"),
    APPLIANCE("옵션 가전"),
    ETC("기타");

    private final String description;
}
