package com.wagle.wagleserver.exception;

import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 전역 예외 처리. 모든 에러 응답은 { "code": "...", "message": "..." } 형태.
 * - 의도한 예외(BusinessException 등)만 메시지를 그대로 내려줌
 * - DB/메일/기타 예상 못한 예외는 내부 내용(SQL 등)을 숨기고 일반 문구만 응답, 상세는 서버 로그에만 남김
 * - 405, 잘못된 JSON 등 Spring MVC 표준 예외는 ResponseEntityExceptionHandler가 알맞은 상태코드로 처리
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        return build(e.getErrorCode());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException e) {
        return build(ErrorCode.UNAUTHORIZED);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException e) {
        return build(ErrorCode.FORBIDDEN);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException e) {
        return badRequest(e.getMessage());
    }

    // new RuntimeException("축제를 찾을 수 없습니다.") 같은 의도된 예외만 메시지 노출
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntime(RuntimeException e) {
        if (e.getClass() == RuntimeException.class) {
            return badRequest(e.getMessage());
        }
        return internalError(e);
    }

    @ExceptionHandler({DataAccessException.class, PersistenceException.class, MailException.class})
    public ResponseEntity<ErrorResponse> handleInfrastructure(Exception e) {
        return internalError(e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAny(Exception e) {
        return internalError(e);
    }

    private ResponseEntity<ErrorResponse> build(ErrorCode errorCode) {
        return ResponseEntity.status(errorCode.getStatus()).body(ErrorResponse.of(errorCode));
    }

    private ResponseEntity<ErrorResponse> badRequest(String message) {
        return ResponseEntity.status(ErrorCode.BAD_REQUEST.getStatus())
                .body(new ErrorResponse(ErrorCode.BAD_REQUEST.name(), message));
    }

    private ResponseEntity<ErrorResponse> internalError(Exception e) {
        log.error("Unhandled exception", e);
        return build(ErrorCode.INTERNAL_ERROR);
    }
}
