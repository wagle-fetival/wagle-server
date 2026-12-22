package com.wagle.wagleserver.exception;

import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 전역 예외 처리. 모든 에러 응답은 { "code": "...", "message": "..." } 형태.
 * - 의도한 예외(BusinessException 등)만 메시지를 그대로 내려줌
 * - DB/메일/기타 예상 못한 예외는 내부 내용(SQL 등)을 숨기고 일반 문구만 응답, 상세는 서버 로그에만 남김
 * - 405, 잘못된 JSON 등 Spring MVC 표준 예외는 ResponseEntityExceptionHandler가 상태코드를 정하고,
 *   응답 본문만 handleExceptionInternal에서 { code, message } 형식으로 바꾼다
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

    /**
     * Spring MVC 표준 예외(타입 오류, 필수 값 누락, 잘못된 JSON, 405, 415, 404 등)의 응답 본문을
     * 기본 ProblemDetail 대신 { code, message }로 바꾼다. 상태코드와 헤더(예: 405의 Allow)는 그대로 유지.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.is5xxServerError()) {
            log.error("Unhandled exception", ex);
            return ResponseEntity.status(statusCode).headers(headers).body(ErrorResponse.of(ErrorCode.INTERNAL_ERROR));
        }
        return ResponseEntity.status(statusCode).headers(headers).body(toErrorResponse(ex, statusCode));
    }

    private ErrorResponse toErrorResponse(Exception ex, HttpStatusCode statusCode) {
        if (ex instanceof TypeMismatchException e) {
            // ?grade=abc 처럼 타입이 맞지 않는 값. 파라미터 이름만 알려주고 변환 상세는 숨긴다
            String name = e.getPropertyName();
            return name == null ? ErrorResponse.of(ErrorCode.INVALID_PARAMETER)
                    : new ErrorResponse(ErrorCode.INVALID_PARAMETER.name(), "'" + name + "' 값의 형식이 올바르지 않습니다.");
        }
        if (ex instanceof MissingServletRequestParameterException e) {
            return missing(e.getParameterName());
        }
        if (ex instanceof MissingServletRequestPartException e) {
            return missing(e.getRequestPartName());
        }
        if (ex instanceof HttpMessageNotReadableException) {
            return ErrorResponse.of(ErrorCode.INVALID_REQUEST_BODY);
        }
        if (ex instanceof HttpRequestMethodNotSupportedException) {
            return ErrorResponse.of(ErrorCode.METHOD_NOT_ALLOWED);
        }
        if (ex instanceof MaxUploadSizeExceededException) {
            return ErrorResponse.of(ErrorCode.FILE_TOO_LARGE);
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return ErrorResponse.of(ErrorCode.UNSUPPORTED_MEDIA_TYPE);
        }
        if (ex instanceof NoResourceFoundException || ex instanceof NoHandlerFoundException
                || statusCode.value() == HttpStatus.NOT_FOUND.value()) {
            return ErrorResponse.of(ErrorCode.NOT_FOUND);
        }
        return ErrorResponse.of(ErrorCode.BAD_REQUEST);
    }

    private ErrorResponse missing(String name) {
        return new ErrorResponse(ErrorCode.MISSING_PARAMETER.name(), "필수 값 '" + name + "'이(가) 없습니다.");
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
