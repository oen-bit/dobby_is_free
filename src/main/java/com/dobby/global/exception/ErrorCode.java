package com.dobby.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "C002", "접근 권한이 없습니다."),
    DUPLICATE_DATA(HttpStatus.CONFLICT, "C003", "이미 존재하는 데이터입니다."),

    // 회원
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "U001", "회원을 찾을 수 없습니다."),
    EMAIL_DUPLICATED(HttpStatus.CONFLICT, "U004", "이미 가입된 이메일입니다."),
    BUSINESS_NUMBER_DUPLICATED(HttpStatus.CONFLICT, "U005", "이미 등록된 사업자등록번호입니다."),

    // 인증
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "A001", "로그인이 필요합니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "A002", "이메일 또는 비밀번호가 올바르지 않습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "A003", "다시 로그인해 주세요."),
    NOT_REPAIR_BUSINESS(HttpStatus.FORBIDDEN, "U002", "수리·설비 업종 기업 회원만 이용할 수 있습니다."),
    SERVICE_AREA_NOT_SET(HttpStatus.BAD_REQUEST, "U003", "활동 지역(위치·반경)을 먼저 등록해 주세요."),

    // 수리 요청
    REPAIR_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "R001", "수리 요청을 찾을 수 없습니다."),
    REPAIR_REQUEST_NOT_OPEN(HttpStatus.CONFLICT, "R002", "견적을 받는 중인 요청이 아닙니다."),
    INVALID_REPAIR_STATUS(HttpStatus.CONFLICT, "R003", "현재 상태에서는 처리할 수 없습니다."),
    OUT_OF_SERVICE_AREA(HttpStatus.FORBIDDEN, "R004", "활동 지역 밖의 요청입니다."),

    // 견적(입찰)
    BID_NOT_FOUND(HttpStatus.NOT_FOUND, "B001", "견적을 찾을 수 없습니다."),
    BID_ALREADY_SUBMITTED(HttpStatus.CONFLICT, "B002", "이미 이 요청에 견적을 제출했습니다."),
    BID_NOT_PENDING(HttpStatus.CONFLICT, "B003", "검토 대기 중인 견적만 처리할 수 있습니다."),

    // 메시지
    CONVERSATION_CLOSED(HttpStatus.CONFLICT, "M001", "종료된 대화에는 메시지를 보낼 수 없습니다."),

    // 파일
    FILE_EMPTY(HttpStatus.BAD_REQUEST, "F001", "업로드할 파일이 없습니다."),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "F002", "파일은 10MB 이하만 올릴 수 있습니다."),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "F003", "이미지 파일(JPG, PNG, WEBP, GIF, HEIC)만 올릴 수 있습니다."),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "F004", "파일을 찾을 수 없습니다."),
    FILE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "F005", "파일 저장에 실패했습니다."),

    // 계약
    LEASE_NOT_FOUND(HttpStatus.NOT_FOUND, "L001", "계약을 찾을 수 없습니다."),
    INVALID_INVITE_CODE(HttpStatus.NOT_FOUND, "L002", "유효하지 않은 초대 코드입니다."),
    LEASE_ALREADY_JOINED(HttpStatus.CONFLICT, "L003", "이미 상대방이 연결된 계약입니다."),
    NOT_LEASE_PARTICIPANT(HttpStatus.FORBIDDEN, "L004", "이 계약의 당사자가 아닙니다."),
    LEASE_ENDED(HttpStatus.CONFLICT, "L005", "종료된 계약입니다."),
    INVALID_LEASE_PERIOD(HttpStatus.BAD_REQUEST, "L006", "계약 종료일은 시작일 이후여야 합니다."),

    // 하자 아카이빙·상호 동의
    DEFECT_NOT_FOUND(HttpStatus.NOT_FOUND, "D001", "하자 기록을 찾을 수 없습니다."),
    DEFECT_LOCKED(HttpStatus.CONFLICT, "D002", "양측이 동의한 기록은 수정·삭제할 수 없습니다."),
    CANNOT_CONSENT_OWN(HttpStatus.FORBIDDEN, "D003", "본인이 작성한 기록에는 동의·이의를 할 수 없습니다."),
    NO_COUNTERPART(HttpStatus.CONFLICT, "D004", "계약 상대방이 아직 연결되지 않았습니다."),
    DEFECT_ALREADY_DECIDED(HttpStatus.CONFLICT, "D005", "이미 확인이 끝난 기록입니다."),
    INVALID_PHOTO(HttpStatus.BAD_REQUEST, "D006", "본인이 업로드한 사진만 첨부할 수 있습니다."),

    // 커뮤니티
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "P001", "게시글을 찾을 수 없습니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "P002", "댓글을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
