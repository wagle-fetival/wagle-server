package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LocationServiceTest {

    private LocationRepository locationRepository;
    private LocationService locationService;

    @BeforeEach
    void setUp() {
        locationRepository = mock(LocationRepository.class);
        locationService = new LocationService(locationRepository);
        when(locationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 등록과_검증() {
        assertThat(locationService.createLocation(" 본관 1층 ").getName()).isEqualTo("본관 1층");
        assertError(() -> locationService.createLocation(" "), ErrorCode.LOCATION_NAME_INVALID);

        when(locationRepository.existsByName("운동장")).thenReturn(true);
        assertError(() -> locationService.createLocation("운동장"), ErrorCode.LOCATION_NAME_DUPLICATED);
    }

    @Test
    void 부스가_사용중이면_삭제_거부() {
        when(locationRepository.findById(1L)).thenReturn(Optional.of(location(1L)));
        when(locationRepository.isUsedByBooth(1L)).thenReturn(true);

        assertError(() -> locationService.deleteLocation(1L), ErrorCode.LOCATION_IN_USE);
        verify(locationRepository, never()).delete(any());
    }

    @Test
    void 공연이_사용중이면_삭제_거부() {
        when(locationRepository.findById(2L)).thenReturn(Optional.of(location(2L)));
        when(locationRepository.isUsedByPerformance(2L)).thenReturn(true);

        assertError(() -> locationService.deleteLocation(2L), ErrorCode.LOCATION_IN_USE);
        verify(locationRepository, never()).delete(any());
    }

    @Test
    void 사용하지_않으면_삭제() {
        Location location = location(3L);
        when(locationRepository.findById(3L)).thenReturn(Optional.of(location));

        locationService.deleteLocation(3L);

        verify(locationRepository).delete(location);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    private Location location(Long id) {
        Location location = new Location();
        location.setId(id);
        location.setName("위치" + id);
        return location;
    }
}
