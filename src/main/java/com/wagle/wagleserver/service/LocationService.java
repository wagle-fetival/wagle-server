package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class LocationService {

    private static final int NAME_MAX_LENGTH = 50;

    private final LocationRepository locationRepository;

    public LocationService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    /** 위치 등록 (관리자). 이름은 앞뒤 공백 제거, 1~50자, 중복 불가 */
    @Transactional
    public Location createLocation(String name) {
        String validName = validateName(name);
        if (locationRepository.existsByName(validName)) {
            throw new BusinessException(ErrorCode.LOCATION_NAME_DUPLICATED);
        }
        Location location = new Location();
        location.setName(validName);
        return locationRepository.save(location);
    }

    public List<Location> getAllLocations() {
        return locationRepository.findAll();
    }

    public Optional<Location> getLocation(Long locationId) {
        return locationRepository.findById(locationId);
    }

    /** 위치 이름 수정 (관리자) */
    @Transactional
    public Location updateLocation(Long locationId, String name) {
        Location location = find(locationId);
        String validName = validateName(name);
        if (locationRepository.existsByNameAndIdNot(validName, locationId)) {
            throw new BusinessException(ErrorCode.LOCATION_NAME_DUPLICATED);
        }
        location.setName(validName);
        return locationRepository.save(location);
    }

    /** 위치 삭제 (관리자). 삭제되지 않은 부스나 공연이 사용 중이면 LOCATION_IN_USE */
    @Transactional
    public void deleteLocation(Long locationId) {
        Location location = find(locationId);
        if (locationRepository.isUsedByBooth(locationId) || locationRepository.isUsedByPerformance(locationId)) {
            throw new BusinessException(ErrorCode.LOCATION_IN_USE);
        }
        locationRepository.delete(location);
    }

    private Location find(Long locationId) {
        return locationRepository.findById(locationId)
                .orElseThrow(() -> new RuntimeException("위치 정보를 찾을 수 없습니다."));
    }

    private String validateName(String name) {
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.LOCATION_NAME_INVALID);
        }
        return trimmed;
    }
}
