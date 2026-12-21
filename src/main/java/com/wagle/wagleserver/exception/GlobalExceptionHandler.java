package com.wagle.wagleserver.exception;

import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 전역 예외 처리.
 * - 우리가 의도해서 던진 예외(비즈니스 메시지)만 메시지를 그대로 내려줌
 * - DB/메일/기타 예상 못한 예외는 내부 내용(SQL 등)을 숨기고 일반 문구만 응답, 상세는 서버 로그에만 남김
 * - 405, 잘못된 JSON 등 Spring MVC 표준 예외는 ResponseEntityExceptionHandler가 알맞은 상태코드로 처리
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String GENERIC_MESSAGE = "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요.";

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<String> handleUnauthorized(UnauthorizedException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<String> handleForbidden(ForbiddenException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    }

    // new RuntimeException("축제를 찾을 수 없습니다.") 같은 의도된 예외만 메시지 노출
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntime(RuntimeException e) {
        if (e.getClass() == RuntimeException.class) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
        return internalError(e);
    }

    @ExceptionHandler({DataAccessException.class, PersistenceException.class, MailException.class})
    public ResponseEntity<String> handleInfrastructure(Exception e) {
        return internalError(e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleAny(Exception e) {
        return internalError(e);
    }

    private ResponseEntity<String> internalError(Exception e) {
        log.error("Unhandled exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(GENERIC_MESSAGE);
    }
}
