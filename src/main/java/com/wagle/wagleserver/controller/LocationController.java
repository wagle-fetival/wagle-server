package com.wagle.wagleserver.controller;

import com.wagle.wagleserver.dto.LocationRequest;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.service.AdminGuard;
import com.wagle.wagleserver.service.LocationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
@RequestMapping("/api/location")
public class LocationController {

    private final LocationService locationService;
    private final AdminGuard adminGuard;

    public LocationController(LocationService locationService, AdminGuard adminGuard) {
        this.locationService = locationService;
        this.adminGuard = adminGuard;
    }

    @GetMapping
    public ResponseEntity<List<Location>> getAllLocations() {
        return ResponseEntity.ok(locationService.getAllLocations());
    }

    @GetMapping("/{locationId}")
    public ResponseEntity<Location> getLocation(@PathVariable Long locationId) {
        Location location = locationService.getLocation(locationId)
                .orElseThrow(() -> new RuntimeException("위치 정보를 찾을 수 없습니다."));
        return ResponseEntity.ok(location);
    }

    /** 위치 등록 (관리자) */
    @PostMapping
    public ResponseEntity<Location> createLocation(@RequestBody LocationRequest request, HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createLocation(request.name()));
    }

    /** 위치 이름 수정 (관리자) */
    @PatchMapping("/{locationId}")
    public ResponseEntity<Location> updateLocation(@PathVariable Long locationId,
                                                   @RequestBody LocationRequest request,
                                                   HttpSession session) {
        adminGuard.requireAdmin(session);
        return ResponseEntity.ok(locationService.updateLocation(locationId, request.name()));
    }

    /** 위치 삭제 (관리자). 사용 중이면 409 */
    @DeleteMapping("/{locationId}")
    public ResponseEntity<String> deleteLocation(@PathVariable Long locationId, HttpSession session) {
        adminGuard.requireAdmin(session);
        locationService.deleteLocation(locationId);
        return ResponseEntity.ok("위치가 삭제되었습니다.");
    }

}