package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothCreateRequest;
import com.wagle.wagleserver.dto.BoothUpdateRequest;
import com.wagle.wagleserver.dto.BoothDeleteRequest;
import com.wagle.wagleserver.dto.BoothResponse;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.entity.Category;
import com.wagle.wagleserver.entity.Location;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.BoothRepository;
import com.wagle.wagleserver.repository.BoothSeatRepository;
import com.wagle.wagleserver.repository.CategoryRepository;
import com.wagle.wagleserver.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BoothService {

    private static final int NAME_MAX_LENGTH = 255;

    private final BoothRepository boothRepository;
    private final CategoryRepository categoryRepository;
    private final LocationRepository locationRepository;
    private final AdminGuard adminGuard;
    private final BoothSeatRepository boothSeatRepository;

    public BoothService(BoothRepository boothRepository,
                        CategoryRepository categoryRepository,
                        LocationRepository locationRepository,
                        AdminGuard adminGuard,
                        BoothSeatRepository boothSeatRepository) {
        this.boothRepository = boothRepository;
        this.categoryRepository = categoryRepository;
        this.locationRepository = locationRepository;
        this.adminGuard = adminGuard;
        this.boothSeatRepository = boothSeatRepository;
    }

    /** 부스 1건을 카테고리/위치 이름이 포함된 응답으로 변환 */
    public BoothResponse toResponse(Booth booth) {
        String categoryName = booth.getCategoryId() == null ? null
                : categoryRepository.findById(booth.getCategoryId()).map(Category::getName).orElse(null);
        String locationName = booth.getLocationId() == null ? null
                : locationRepository.findById(booth.getLocationId()).map(Location::getName).orElse(null);
        return BoothResponse.of(booth, categoryName, locationName);
    }

    /** 부스 목록 변환. 카테고리/위치는 한 번에 조회해서 N+1 쿼리를 피한다 */
    public List<BoothResponse> toResponses(List<Booth> booths) {
        Map<Long, String> categoryNames = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        Map<Long, String> locationNames = locationRepository.findAll().stream()
                .collect(Collectors.toMap(Location::getId, Location::getName));
        return booths.stream()
                .map(booth -> BoothResponse.of(booth,
                        booth.getCategoryId() == null ? null : categoryNames.get(booth.getCategoryId()),
                        booth.getLocationId() == null ? null : locationNames.get(booth.getLocationId())))
                .toList();
    }

    public Booth createBooth(BoothCreateRequest request, Long loginUserId) {
        Booth booth = new Booth();
        booth.setFestivalId(request.getFestivalId());
        booth.setUserId(loginUserId); // body의 userId는 무시하고 세션 유저 사용
        booth.setCategoryId(request.getCategoryId());
        booth.setLocationId(request.getLocationId());
        booth.setGrade(validateGrade(request.getGrade()));
        booth.setName(validateName(request.getName()));
        booth.setDescription(request.getDescription());
        booth.setPassword(EditPassword.normalize(request.getPassword()));
        booth.setIsDeleted(false);

        return boothRepository.save(booth);
    }

    /**
     * 삭제되지 않은 부스 검색. 모든 조건은 선택.
     * keyword는 부스 이름 또는 카테고리 이름에 포함되면 매칭 (대소문자 무시, 앞뒤 공백 제거)
     * grade는 1~3 (범위 밖이면 INVALID_GRADE)
     */
    public List<Booth> searchBooths(Long festivalId, String keyword, Long categoryId, Integer grade) {
        validateGrade(grade);
        String keywordPattern = null;
        if (keyword != null && !keyword.isBlank()) {
            String escaped = keyword.trim().toLowerCase()
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");
            keywordPattern = "%" + escaped + "%";
        }
        return boothRepository.search(festivalId, categoryId, grade, keywordPattern);
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.length() > NAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.BOOTH_NAME_INVALID);
        }
        return name;
    }

    /** 학년은 1~3만 허용. null(미지정)은 그대로 통과 */
    private Integer validateGrade(Integer grade) {
        if (grade != null && (grade < 1 || grade > 3)) {
            throw new BusinessException(ErrorCode.INVALID_GRADE);
        }
        return grade;
    }

    public Optional<Booth> getBooth(Long boothId) {
        return boothRepository.findById(boothId);
    }

   /** 부스 수정. 일반 사용자는 본인 부스 + 비밀번호 일치(비밀번호 없이 등록했으면 생략), 관리자는 모든 부스 */
   public Booth updateBooth(Long boothId, BoothUpdateRequest request, Long loginUserId) {
    Booth booth = boothRepository.findById(boothId)
            .orElseThrow(() -> new RuntimeException("부스를 찾을 수 없습니다."));
    boolean admin = adminGuard.isAdmin(loginUserId);

    if (!admin && !booth.getUserId().equals(loginUserId)) {
        throw new RuntimeException("본인이 등록한 부스만 수정할 수 있습니다.");
    }

    if (!admin && !EditPassword.matches(booth.getPassword(), request.getPassword())) {
        throw new RuntimeException("비밀번호가 일치하지 않습니다.");
    }

    if (request.getName() != null && !request.getName().isBlank()) {
        booth.setName(validateName(request.getName()));
    }

    if (request.getDescription() != null && !request.getDescription().isBlank()) {
        booth.setDescription(request.getDescription());
    }

    if (request.getGrade() != null) {
        booth.setGrade(validateGrade(request.getGrade()));
    }

    return boothRepository.save(booth);
}

/** 부스 삭제. 일반 사용자는 본인 부스 + 비밀번호 일치(비밀번호 없이 등록했으면 생략), 관리자는 모든 부스. 신청한 자리도 반납한다 */
@Transactional
public void deleteBooth(Long boothId, BoothDeleteRequest request, Long loginUserId) {
    Booth booth = boothRepository.findById(boothId)
            .orElseThrow(() -> new RuntimeException("부스를 찾을 수 없습니다."));
    boolean admin = adminGuard.isAdmin(loginUserId);

    if (!admin && !booth.getUserId().equals(loginUserId)) {
        throw new RuntimeException("본인이 등록한 부스만 삭제할 수 있습니다.");
    }

    if (booth.getIsDeleted()) {
        throw new RuntimeException("이미 삭제된 부스입니다.");
    }

    if (!admin && !EditPassword.matches(booth.getPassword(), request == null ? null : request.getPassword())) {
        throw new RuntimeException("비밀번호가 일치하지 않습니다.");
    }

    booth.setIsDeleted(true);
    boothRepository.save(booth);
    boothSeatRepository.deleteByBoothId(boothId);
}
}