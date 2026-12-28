package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.SchoolEventRequest;
import com.wagle.wagleserver.dto.SchoolEventResponse;
import com.wagle.wagleserver.entity.SchoolEvent;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.SchoolEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SchoolEventService {

    private static final int TITLE_MAX_LENGTH = 100;
    private static final int HOST_MAX_LENGTH = 50;
    private static final int LOCATION_MAX_LENGTH = 100;
    private static final int DESCRIPTION_MAX_LENGTH = 2000;

    private final SchoolEventRepository schoolEventRepository;

    public SchoolEventService(SchoolEventRepository schoolEventRepository) {
        this.schoolEventRepository = schoolEventRepository;
    }

    /** 행사 목록 (시작일이 빠른 순). host가 없거나 비어 있으면 전체 */
    public List<SchoolEventResponse> getSchoolEvents(String host) {
        String hostFilter = host == null || host.isBlank() ? null : host.trim();
        return schoolEventRepository.search(hostFilter).stream().map(SchoolEventResponse::of).toList();
    }

    public SchoolEventResponse getSchoolEvent(Long id) {
        return SchoolEventResponse.of(find(id));
    }

    /** 행사 등록 (관리자) */
    @Transactional
    public SchoolEventResponse createSchoolEvent(SchoolEventRequest request) {
        LocalDate startDate = request.startDate();
        LocalDate endDate = request.endDate() == null ? startDate : request.endDate();
        if (startDate == null || endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.SCHOOL_EVENT_DATE_INVALID);
        }

        SchoolEvent event = new SchoolEvent();
        event.setTitle(requireText(request.title(), TITLE_MAX_LENGTH, ErrorCode.SCHOOL_EVENT_TITLE_INVALID));
        event.setHost(requireText(request.host(), HOST_MAX_LENGTH, ErrorCode.SCHOOL_EVENT_HOST_INVALID));
        event.setStartDate(startDate);
        event.setEndDate(endDate);
        event.setLocation(optionalText(request.location(), LOCATION_MAX_LENGTH,
                ErrorCode.SCHOOL_EVENT_LOCATION_TOO_LONG));
        event.setDescription(optionalText(request.description(), DESCRIPTION_MAX_LENGTH,
                ErrorCode.SCHOOL_EVENT_DESCRIPTION_TOO_LONG));
        return SchoolEventResponse.of(schoolEventRepository.save(event));
    }

    /** 행사 삭제 (관리자) */
    @Transactional
    public void deleteSchoolEvent(Long id) {
        schoolEventRepository.delete(find(id));
    }

    private SchoolEvent find(Long id) {
        return schoolEventRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.SCHOOL_EVENT_NOT_FOUND));
    }

    private String requireText(String text, int maxLength, ErrorCode errorCode) {
        String trimmed = optionalText(text, maxLength, errorCode);
        if (trimmed == null) {
            throw new BusinessException(errorCode);
        }
        return trimmed;
    }

    // 비어 있으면 null로 저장한다
    private String optionalText(String text, int maxLength, ErrorCode errorCode) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        if (trimmed.length() > maxLength) {
            throw new BusinessException(errorCode);
        }
        return trimmed;
    }
}
