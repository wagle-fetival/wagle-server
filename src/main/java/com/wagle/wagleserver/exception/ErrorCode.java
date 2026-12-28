package com.wagle.wagleserver.exception;

import org.springframework.http.HttpStatus;

/** 프론트에서 구분할 수 있는 에러 코드. 응답: { "code": "...", "message": "..." } */
public enum ErrorCode {

    // DataGSM OAuth 로그인
    OAUTH_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE, "DataGSM 로그인이 아직 설정되지 않았습니다."),
    OAUTH_REDIRECT_URI_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "허용되지 않은 리다이렉트 주소입니다."),
    OAUTH_STATE_INVALID(HttpStatus.BAD_REQUEST, "로그인 요청이 만료되었거나 올바르지 않습니다. 다시 로그인해주세요."),
    OAUTH_CODE_INVALID(HttpStatus.BAD_REQUEST, "인증 코드가 만료되었거나 올바르지 않습니다. 다시 로그인해주세요."),
    OAUTH_PROFILE_NOT_FOUND(HttpStatus.FORBIDDEN, "DataGSM에 등록된 학생·교사 정보가 없습니다."),
    OAUTH_SERVER_ERROR(HttpStatus.BAD_GATEWAY, "DataGSM 서버와 통신하지 못했습니다. 잠시 후 다시 시도해주세요."),

    // 회원 정보
    EMAIL_DOMAIN_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "gsm.hs.kr 이메일만 가입 가능합니다."),
    INVALID_NAME(HttpStatus.BAD_REQUEST, "이름은 한글 2~5자여야 합니다."),

    // 프로필 사진
    PROFILE_IMAGE_EMPTY(HttpStatus.BAD_REQUEST, "업로드할 이미지 파일을 선택해주세요."),
    PROFILE_IMAGE_INVALID_TYPE(HttpStatus.BAD_REQUEST, "이미지는 jpg, png, webp 파일만 업로드할 수 있습니다."),
    FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "파일은 5MB 이하여야 합니다."),

    // 공연
    INVALID_GENRE_LENGTH(HttpStatus.BAD_REQUEST, "장르는 50자 이하여야 합니다."),
    INVALID_PERFORMANCE_TIME(HttpStatus.BAD_REQUEST, "종료 시간은 시작 시간보다 빠를 수 없습니다."),
    LOCATION_NOT_FOUND(HttpStatus.BAD_REQUEST, "위치 정보를 찾을 수 없습니다."),

    // 명예의 전당
    HALL_OF_FAME_NOT_FOUND(HttpStatus.NOT_FOUND, "명예의 전당 기록을 찾을 수 없습니다."),
    HALL_OF_FAME_YEAR_INVALID(HttpStatus.BAD_REQUEST, "연도는 2000~2100 사이여야 합니다."),
    HALL_OF_FAME_RANK_INVALID(HttpStatus.BAD_REQUEST, "순위는 1 이상이어야 합니다."),
    HALL_OF_FAME_TEXT_INVALID(HttpStatus.BAD_REQUEST, "수상명, 팀 이름, 제목은 1~100자여야 합니다."),
    HALL_OF_FAME_DESCRIPTION_INVALID(HttpStatus.BAD_REQUEST, "설명은 1~2000자여야 합니다."),
    HALL_OF_FAME_IMAGE_URL_TOO_LONG(HttpStatus.BAD_REQUEST, "이미지 주소는 500자 이하여야 합니다."),

    // 관리자 / 채팅
    ADMIN_ONLY(HttpStatus.FORBIDDEN, "관리자만 사용할 수 있습니다."),
    CHAT_LOCKED(HttpStatus.FORBIDDEN, "현재 채팅이 잠겨 있습니다."),
    CHAT_NOT_FESTIVAL_DAY(HttpStatus.FORBIDDEN, "채팅은 축제 당일에만 보낼 수 있습니다."),
    CHAT_CONTENT_EMPTY(HttpStatus.BAD_REQUEST, "메시지 내용을 입력해주세요."),
    CHAT_CONTENT_TOO_LONG(HttpStatus.BAD_REQUEST, "메시지는 200자 이하여야 합니다."),

    // 욕설 검열 (채팅, 후기)
    PROFANITY_DETECTED(HttpStatus.BAD_REQUEST, "부적절한 언어가 감지되었습니다."),

    // 체육대회 대진표
    BRACKET_NOT_FOUND(HttpStatus.NOT_FOUND, "대진표를 찾을 수 없습니다."),
    BRACKET_SPORT_INVALID(HttpStatus.BAD_REQUEST, "종목은 1~50자여야 합니다."),
    BRACKET_ROOT_REQUIRED(HttpStatus.BAD_REQUEST, "대진표 내용(root)을 입력해주세요."),
    BRACKET_CHILDREN_INVALID(HttpStatus.BAD_REQUEST, "아래 칸(children)은 없거나 정확히 2개여야 합니다."),
    BRACKET_TEAM_MISMATCH(HttpStatus.BAD_REQUEST, "위 칸의 팀은 바로 아래 두 칸의 팀 중 하나여야 합니다."),
    BRACKET_TEAM_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, "대진표의 팀 이름은 50자 이하여야 합니다."),
    BRACKET_TOO_DEEP(HttpStatus.BAD_REQUEST, "대진표는 최대 7단계(64팀)까지 등록할 수 있습니다."),

    // 공통
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "본인 계정만 수정/삭제할 수 있습니다."),
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "요청 값의 형식이 올바르지 않습니다."),
    MISSING_PARAMETER(HttpStatus.BAD_REQUEST, "필수 요청 값이 없습니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "요청 본문(JSON) 형식이 올바르지 않습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
    FESTIVAL_NOT_FOUND(HttpStatus.NOT_FOUND, "축제를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 Content-Type입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다. 잠시 후 다시 시도해주세요."),

    // 카테고리 / 위치 관리 (관리자)
    CATEGORY_NAME_INVALID(HttpStatus.BAD_REQUEST, "카테고리 이름은 1~50자여야 합니다."),
    CATEGORY_NAME_DUPLICATED(HttpStatus.CONFLICT, "이미 있는 카테고리 이름입니다."),
    CATEGORY_IN_USE(HttpStatus.CONFLICT, "이 카테고리를 사용하는 부스가 있어 삭제할 수 없습니다."),
    LOCATION_NAME_INVALID(HttpStatus.BAD_REQUEST, "위치 이름은 1~50자여야 합니다."),
    LOCATION_NAME_DUPLICATED(HttpStatus.CONFLICT, "이미 있는 위치 이름입니다."),
    LOCATION_IN_USE(HttpStatus.CONFLICT, "이 위치를 사용하는 부스나 공연이 있어 삭제할 수 없습니다."),

    // 축제 참가 팀
    TEAM_NOT_FOUND(HttpStatus.NOT_FOUND, "참가 팀을 찾을 수 없습니다."),
    TEAM_NAME_INVALID(HttpStatus.BAD_REQUEST, "팀 이름은 1~100자여야 합니다."),
    TEAM_DESCRIPTION_INVALID(HttpStatus.BAD_REQUEST, "팀 소개는 1~2000자여야 합니다."),
    TEAM_MEMBERS_TOO_LONG(HttpStatus.BAD_REQUEST, "팀원은 500자 이하여야 합니다."),
    TEAM_IMAGE_URL_TOO_LONG(HttpStatus.BAD_REQUEST, "이미지 주소는 500자 이하여야 합니다."),

    // 부스 포스터
    BOOTH_POSTER_EMPTY(HttpStatus.BAD_REQUEST, "업로드할 포스터 이미지를 선택해주세요."),
    BOOTH_POSTER_INVALID_TYPE(HttpStatus.BAD_REQUEST, "포스터는 jpg, png, webp 파일만 업로드할 수 있습니다."),
    BOOTH_POSTER_FORBIDDEN(HttpStatus.FORBIDDEN, "본인이 등록한 부스의 포스터만 바꿀 수 있습니다."),

    // 부스 자리
    BOOTH_SEAT_INVALID(HttpStatus.BAD_REQUEST, "자리는 A1~D6 중 하나여야 합니다."),
    BOOTH_SEAT_TAKEN(HttpStatus.CONFLICT, "이미 신청된 자리입니다. 다른 자리를 골라주세요."),
    BOOTH_SEAT_FORBIDDEN(HttpStatus.FORBIDDEN, "본인이 등록한 부스의 자리만 바꿀 수 있습니다."),

    // 학교 자체 행사
    SCHOOL_EVENT_NOT_FOUND(HttpStatus.NOT_FOUND, "행사를 찾을 수 없습니다."),
    SCHOOL_EVENT_TITLE_INVALID(HttpStatus.BAD_REQUEST, "행사 이름은 1~100자여야 합니다."),
    SCHOOL_EVENT_HOST_INVALID(HttpStatus.BAD_REQUEST, "주최는 1~50자여야 합니다."),
    SCHOOL_EVENT_DATE_INVALID(HttpStatus.BAD_REQUEST, "시작일은 필수이고, 종료일은 시작일보다 빠를 수 없습니다."),
    SCHOOL_EVENT_LOCATION_TOO_LONG(HttpStatus.BAD_REQUEST, "장소는 100자 이하여야 합니다."),
    SCHOOL_EVENT_DESCRIPTION_TOO_LONG(HttpStatus.BAD_REQUEST, "설명은 2000자 이하여야 합니다."),

    // 부스·공연 등록
    BOOTH_NAME_INVALID(HttpStatus.BAD_REQUEST, "부스 이름은 1~255자여야 합니다."),
    EDIT_PASSWORD_TOO_LONG(HttpStatus.BAD_REQUEST, "비밀번호는 4자 이하여야 합니다."),

    // 부스 학년
    INVALID_GRADE(HttpStatus.BAD_REQUEST, "학년은 1~3 중 하나여야 합니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() { return status; }
    public String getMessage() { return message; }
}
