package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothResponse;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.entity.Category;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.repository.BoothRepository;
import com.wagle.wagleserver.repository.CategoryRepository;
import com.wagle.wagleserver.repository.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BoothServiceTest {

    private BoothRepository boothRepository;
    private CategoryRepository categoryRepository;
    private LocationRepository locationRepository;
    private BoothService boothService;

    @BeforeEach
    void setUp() {
        boothRepository = mock(BoothRepository.class);
        categoryRepository = mock(CategoryRepository.class);
        locationRepository = mock(LocationRepository.class);
        boothService = new BoothService(boothRepository, categoryRepository, locationRepository);
    }

    @Test
    void 검색어가_없으면_패턴은_null() {
        boothService.searchBooths(1L, "   ", null, null);
        verify(boothRepository).search(1L, null, null, null);
    }

    @Test
    void 검색어는_공백제거_소문자_부분일치_패턴으로_변환() {
        boothService.searchBooths(null, "  VR ", 2L, null);
        verify(boothRepository).search(null, 2L, null, "%vr%");
    }

    @Test
    void LIKE_와일드카드는_이스케이프() {
        boothService.searchBooths(null, "100%_!", null, null);
        verify(boothRepository).search(null, null, null, "%100!%!_!!%");
    }

    @Test
    void 목록_응답에_카테고리와_위치_이름_포함() {
        when(categoryRepository.findAll()).thenReturn(List.of(category(1L, "음식")));
        when(locationRepository.findAll()).thenReturn(List.of(location(1L, "운동장")));

        Booth withNames = booth(10L, 1L, 1L);
        Booth withoutIds = booth(11L, null, null);
        Booth unknownIds = booth(12L, 99L, 99L);

        List<BoothResponse> result = boothService.toResponses(List.of(withNames, withoutIds, unknownIds));

        assertThat(result).extracting(BoothResponse::categoryName).containsExactly("음식", null, null);
        assertThat(result).extracting(BoothResponse::locationName).containsExactly("운동장", null, null);
    }

    @Test
    void 단건_응답에_카테고리와_위치_이름_포함() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "음식")));
        when(locationRepository.findById(2L)).thenReturn(Optional.of(location(2L, "강당")));

        BoothResponse response = boothService.toResponse(booth(10L, 1L, 2L));

        assertThat(response.boothId()).isEqualTo(10L);
        assertThat(response.categoryName()).isEqualTo("음식");
        assertThat(response.locationName()).isEqualTo("강당");
    }

    private Booth booth(Long id, Long categoryId, Long locationId) {
        Booth booth = new Booth();
        booth.setBoothId(id);
        booth.setCategoryId(categoryId);
        booth.setLocationId(locationId);
        booth.setName("부스" + id);
        return booth;
    }

    private Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private Location location(Long id, String name) {
        Location location = new Location();
        location.setId(id);
        location.setName(name);
        return location;
    }
}
