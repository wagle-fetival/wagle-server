package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.SchoolEventRequest;
import com.wagle.wagleserver.dto.SchoolEventResponse;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.SchoolEventService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 급식실, 행사기획부 등이 진행하는 학교 자체 행사 */
@RestController
@RequestMapping("/api/school-events")
public class SchoolEventController {

    private final SchoolEventService schoolEventService;
    private final AdminGuard adminGuard;

    public SchoolEventController(SchoolEventService schoolEventService, AdminGuard adminGuard) {
        this.schoolEventService = schoolEventService;
        this.adminGuard = adminGuard;
    }

    /** 행사 목록 (로그인 불필요). 예: /api/school-events?host=급식실 (host 생략 시 전체) */
    @GetMapping
    public ResponseEntity<List<SchoolEventResponse>> getSchoolEvents(@RequestParam(required = false) String host) {
        return ResponseEntity.ok(schoolEventService.getSchoolEvents(host));
    }

    /** 행사 상세 (로그인 불필요) */
    @GetMapping("/{id}")
    public ResponseEntity<SchoolEventResponse> getSchoolEvent(@PathVariable Long id) {
        return ResponseEntity.ok(schoolEventService.getSchoolEvent(id));
    }

    /** 행사 등록 (관리자) */
    @PostMapping
    public ResponseEntity<SchoolEventResponse> createSchoolEvent(@RequestBody SchoolEventRequest request,
                                                                 HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(schoolEventService.createSchoolEvent(request));
    }

    /** 행사 삭제 (관리자) */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteSchoolEvent(@PathVariable Long id, HttpSession session) {
        adminGuard.requireAdmin(session);
        schoolEventService.deleteSchoolEvent(id);
        return ResponseEntity.ok("행사가 삭제되었습니다.");
    }
}
