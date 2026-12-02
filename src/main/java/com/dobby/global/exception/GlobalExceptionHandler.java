package com.dobby.global.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.time.LocalDateTime;

/**
 * 이미 프로젝트에 전역 예외 처리기가 있다면 아래 핸들러만 그쪽으로 옮기세요.
 * (AccessDeniedException은 일부러 잡지 않음 → Spring Security가 403으로 처리)
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public record ErrorResponse(String code, String message, LocalDateTime timestamp) {
        static ErrorResponse of(String code, String message) {
            return new ErrorResponse(code, message, LocalDateTime.now());
        }
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        ErrorCode ec = e.getErrorCode();
        return ResponseEntity.status(ec.getStatus()).body(ErrorResponse.of(ec.getCode(), ec.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .orElse(ErrorCode.INVALID_INPUT.getMessage());
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_INPUT.getCode(), message));
    }

    /** JSON 형식 오류, 없는 enum 값(예: category="ABC") 등 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(ErrorCode.INVALID_INPUT.getCode(), "요청 본문 형식이 올바르지 않습니다."));
    }

    /** 쿼리/경로 파라미터 타입 오류 (예: /posts/abc, ?phase=XYZ) */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(ErrorCode.INVALID_INPUT.getCode(), e.getName() + " 값이 올바르지 않습니다."));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUpload(MaxUploadSizeExceededException e) {
        ErrorCode ec = ErrorCode.FILE_TOO_LARGE;
        return ResponseEntity.status(ec.getStatus()).body(ErrorResponse.of(ec.getCode(), ec.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingPart(MissingServletRequestPartException e) {
        ErrorCode ec = ErrorCode.FILE_EMPTY;
        return ResponseEntity.status(ec.getStatus()).body(ErrorResponse.of(ec.getCode(), ec.getMessage()));
    }

    /** 동시에 같은 요청의 견적을 채택하는 등 충돌 시 */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException e) {
        ErrorCode ec = ErrorCode.INVALID_REPAIR_STATUS;
        return ResponseEntity.status(ec.getStatus())
                .body(ErrorResponse.of(ec.getCode(), "다른 요청과 충돌했습니다. 새로고침 후 다시 시도해 주세요."));
    }

    /** 유니크 제약 위반 (예: 같은 업체가 동시에 두 번 견적 제출) */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException e) {
        ErrorCode ec = ErrorCode.DUPLICATE_DATA;
        return ResponseEntity.status(ec.getStatus()).body(ErrorResponse.of(ec.getCode(), ec.getMessage()));
    }
}
