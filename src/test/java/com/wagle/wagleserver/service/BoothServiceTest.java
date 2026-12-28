package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothCreateRequest;
import com.wagle.wagleserver.dto.BoothDeleteRequest;
import com.wagle.wagleserver.dto.BoothResponse;
import com.wagle.wagleserver.dto.BoothUpdateRequest;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.entity.Category;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.BoothRepository;
import com.wagle.wagleserver.repository.BoothSeatRepository;
import com.wagle.wagleserver.repository.CategoryRepository;
import com.wagle.wagleserver.repository.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BoothServiceTest {

    private static final Long ADMIN = 100L;

    private BoothRepository boothRepository;
    private CategoryRepository categoryRepository;
    private LocationRepository locationRepository;
    private AdminGuard adminGuard;
    private BoothSeatRepository boothSeatRepository;
    private BoothService boothService;

    @BeforeEach
    void setUp() {
        boothRepository = mock(BoothRepository.class);
        categoryRepository = mock(CategoryRepository.class);
        locationRepository = mock(LocationRepository.class);
        adminGuard = mock(AdminGuard.class);
        when(adminGuard.isAdmin(ADMIN)).thenReturn(true);
        boothSeatRepository = mock(BoothSeatRepository.class);
        boothService = new BoothService(boothRepository, categoryRepository, locationRepository, adminGuard,
                boothSeatRepository);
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

    @Test
    void 학년_필터는_그대로_쿼리에_전달() {
        boothService.searchBooths(1L, null, null, 2);
        verify(boothRepository).search(1L, null, 2, null);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 4, -1})
    void 학년_필터가_범위_밖이면_INVALID_GRADE(int grade) {
        assertThatThrownBy(() -> boothService.searchBooths(null, null, null, grade))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_GRADE);
    }

    @Test
    void 등록시_학년_저장_응답에도_포함() {
        when(boothRepository.save(any(Booth.class))).thenAnswer(inv -> inv.getArgument(0));
        BoothCreateRequest request = createRequest(3);

        Booth saved = boothService.createBooth(request, 7L);

        assertThat(saved.getGrade()).isEqualTo(3);
        assertThat(BoothResponse.of(saved, null, null).grade()).isEqualTo(3);
    }

    @Test
    void 등록시_학년을_안_보내면_null() {
        when(boothRepository.save(any(Booth.class))).thenAnswer(inv -> inv.getArgument(0));

        Booth saved = boothService.createBooth(createRequest(null), 7L);

        assertThat(saved.getGrade()).isNull();
    }

    @Test
    void 등록시_학년이_범위_밖이면_저장하지_않고_INVALID_GRADE() {
        assertThatThrownBy(() -> boothService.createBooth(createRequest(5), 7L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_GRADE);
        verify(boothRepository, never()).save(any());
    }

    @Test
    void 수정시_학년을_보내면_변경_안_보내면_유지() {
        Booth booth = booth(10L, null, null);
        booth.setUserId(7L);
        booth.setPassword("1234");
        booth.setGrade(1);
        when(boothRepository.findById(10L)).thenReturn(Optional.of(booth));
        when(boothRepository.save(any(Booth.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(boothService.updateBooth(10L, updateRequest(null), 7L).getGrade()).isEqualTo(1);
        assertThat(boothService.updateBooth(10L, updateRequest(2), 7L).getGrade()).isEqualTo(2);
        assertThatThrownBy(() -> boothService.updateBooth(10L, updateRequest(9), 7L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_GRADE);
        assertThat(booth.getGrade()).isEqualTo(2);
    }

    @Test
    void 관리자는_남의_부스를_비밀번호_없이_수정_삭제() {
        Booth booth = ownedBooth();
        when(boothRepository.save(any(Booth.class))).thenAnswer(inv -> inv.getArgument(0));
        BoothUpdateRequest request = new BoothUpdateRequest();
        request.setName("새 이름");

        assertThat(boothService.updateBooth(10L, request, ADMIN).getName()).isEqualTo("새 이름");
        assertThat(booth.getUserId()).isEqualTo(7L);

        boothService.deleteBooth(10L, null, ADMIN);
        verify(boothSeatRepository).deleteByBoothId(10L); // 신청한 자리 반납
        assertThat(booth.getIsDeleted()).isTrue();
    }

    @Test
    void 학생은_비밀번호를_알아도_남의_부스를_수정_삭제할_수_없다() {
        ownedBooth();

        assertThatThrownBy(() -> boothService.updateBooth(10L, updateRequest(2), 8L))
                .hasMessage("본인이 등록한 부스만 수정할 수 있습니다.");
        assertThatThrownBy(() -> boothService.deleteBooth(10L, deleteRequest("1234"), 8L))
                .hasMessage("본인이 등록한 부스만 삭제할 수 있습니다.");
        verify(boothRepository, never()).save(any());
    }

    @Test
    void 학생은_본인_부스도_비밀번호가_맞아야_삭제() {
        Booth booth = ownedBooth();

        assertThatThrownBy(() -> boothService.deleteBooth(10L, deleteRequest("0000"), 7L))
                .hasMessage("비밀번호가 일치하지 않습니다.");
        assertThatThrownBy(() -> boothService.deleteBooth(10L, null, 7L))
                .hasMessage("비밀번호가 일치하지 않습니다.");

        boothService.deleteBooth(10L, deleteRequest("1234"), 7L);
        assertThat(booth.getIsDeleted()).isTrue();
    }

    @Test
    void 비밀번호_없이_등록하면_본인은_비밀번호_없이_수정_삭제_남은_불가() {
        when(boothRepository.save(any(Booth.class))).thenAnswer(inv -> inv.getArgument(0));
        BoothCreateRequest create = createRequest(null);
        create.setPassword(null);

        Booth booth = boothService.createBooth(create, 7L);
        assertThat(booth.getPassword()).isEmpty();
        when(boothRepository.findById(10L)).thenReturn(Optional.of(booth));

        BoothUpdateRequest update = new BoothUpdateRequest();
        update.setName("새 이름");
        assertThatThrownBy(() -> boothService.updateBooth(10L, update, 8L))
                .hasMessage("본인이 등록한 부스만 수정할 수 있습니다.");
        assertThatThrownBy(() -> boothService.deleteBooth(10L, null, 8L))
                .hasMessage("본인이 등록한 부스만 삭제할 수 있습니다.");

        assertThat(boothService.updateBooth(10L, update, 7L).getName()).isEqualTo("새 이름");
        boothService.deleteBooth(10L, null, 7L);
        assertThat(booth.getIsDeleted()).isTrue();
    }

    @Test
    void 등록시_비밀번호가_4자를_넘으면_저장하지_않고_EDIT_PASSWORD_TOO_LONG() {
        BoothCreateRequest request = createRequest(null);
        request.setPassword("12345");

        assertThatThrownBy(() -> boothService.createBooth(request, 7L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EDIT_PASSWORD_TOO_LONG);
        verify(boothRepository, never()).save(any());
    }

    @Test
    void 등록시_이름이_없거나_255자를_넘으면_BOOTH_NAME_INVALID() {
        for (String name : new String[]{null, " ", "a".repeat(256)}) {
            BoothCreateRequest request = createRequest(null);
            request.setName(name);
            assertThatThrownBy(() -> boothService.createBooth(request, 7L))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.BOOTH_NAME_INVALID);
        }
        verify(boothRepository, never()).save(any());
    }

    private Booth ownedBooth() {
        Booth booth = booth(10L, null, null);
        booth.setUserId(7L);
        booth.setPassword("1234");
        when(boothRepository.findById(10L)).thenReturn(Optional.of(booth));
        return booth;
    }

    private BoothDeleteRequest deleteRequest(String password) {
        BoothDeleteRequest request = new BoothDeleteRequest();
        request.setPassword(password);
        return request;
    }

    private BoothCreateRequest createRequest(Integer grade) {
        BoothCreateRequest request = new BoothCreateRequest();
        request.setFestivalId(1L);
        request.setName("떡볶이");
        request.setPassword("1234");
        request.setGrade(grade);
        return request;
    }

    private BoothUpdateRequest updateRequest(Integer grade) {
        BoothUpdateRequest request = new BoothUpdateRequest();
        request.setPassword("1234");
        request.setGrade(grade);
        return request;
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
