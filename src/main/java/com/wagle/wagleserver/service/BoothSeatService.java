package com.wagle.wagleserver.service;

import com.wagle.wagleserver.dto.BoothSeatResponse;
import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.entity.BoothSeat;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.BoothRepository;
import com.wagle.wagleserver.repository.BoothSeatRepository;
import com.wagle.wagleserver.repository.FestivalRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** 부스 자리 조회/등록/취소. 등록과 취소는 부스를 등록한 본인과 관리자만 가능 (부스 비밀번호는 확인하지 않음) */
@Service
public class BoothSeatService {

    /** 배치도의 전체 자리: A1~A6, B1~B6, C1~C6, D1~D6 */
    static final List<String> SEATS = Stream.of("A", "B", "C", "D")
            .flatMap(section -> IntStream.rangeClosed(1, 6).mapToObj(number -> section + number))
            .toList();

    private final BoothSeatRepository boothSeatRepository;
    private final BoothRepository boothRepository;
    private final FestivalRepository festivalRepository;
    private final AdminGuard adminGuard;

    public BoothSeatService(BoothSeatRepository boothSeatRepository,
                            BoothRepository boothRepository,
                            FestivalRepository festivalRepository,
                            AdminGuard adminGuard) {
        this.boothSeatRepository = boothSeatRepository;
        this.boothRepository = boothRepository;
        this.festivalRepository = festivalRepository;
        this.adminGuard = adminGuard;
    }

    /** 축제의 전체 자리(24칸)를 A1~D6 순서로 조회 */
    public List<BoothSeatResponse> getSeats(Long festivalId) {
        if (!festivalRepository.existsById(festivalId)) {
            throw new BusinessException(ErrorCode.FESTIVAL_NOT_FOUND);
        }
        Map<String, BoothSeat> taken = boothSeatRepository.findByFestivalId(festivalId).stream()
                .collect(Collectors.toMap(BoothSeat::getSeat, Function.identity()));
        Map<Long, Booth> booths = boothRepository
                .findAllById(taken.values().stream().map(BoothSeat::getBoothId).toList()).stream()
                .collect(Collectors.toMap(Booth::getBoothId, Function.identity()));
        return SEATS.stream()
                .map(seat -> {
                    BoothSeat boothSeat = taken.get(seat);
                    return boothSeat == null ? BoothSeatResponse.empty(seat)
                            : BoothSeatResponse.taken(seat, boothSeat.getBoothId(), booths.get(boothSeat.getBoothId()));
                })
                .toList();
    }

    /** 자리 등록. 이미 자리가 있는 부스면 새 자리로 바꾼다. 다른 부스가 쓰는 자리면 BOOTH_SEAT_TAKEN */
    @Transactional
    public BoothSeatResponse assign(Long boothId, String requestedSeat, Long loginUserId) {
        Booth booth = findEditableBooth(boothId, loginUserId);
        String seat = validateSeat(requestedSeat);
        if (booth.getFestivalId() == null) {
            throw new BusinessException(ErrorCode.FESTIVAL_NOT_FOUND);
        }
        boothSeatRepository.findByFestivalIdAndSeat(booth.getFestivalId(), seat)
                .filter(found -> !found.getBoothId().equals(boothId))
                .ifPresent(found -> {
                    throw new BusinessException(ErrorCode.BOOTH_SEAT_TAKEN);
                });

        BoothSeat boothSeat = boothSeatRepository.findByBoothId(boothId).orElseGet(BoothSeat::new);
        boothSeat.setFestivalId(booth.getFestivalId());
        boothSeat.setBoothId(boothId);
        boothSeat.setSeat(seat);
        try {
            boothSeatRepository.saveAndFlush(boothSeat);
        } catch (DataIntegrityViolationException e) {
            // 위 확인을 동시에 통과한 요청은 DB 유니크 제약에서 걸린다
            throw new BusinessException(ErrorCode.BOOTH_SEAT_TAKEN);
        }
        return BoothSeatResponse.taken(seat, boothId, booth);
    }

    /** 자리 취소. 신청한 자리가 없어도 그대로 성공 */
    @Transactional
    public void release(Long boothId, Long loginUserId) {
        findEditableBooth(boothId, loginUserId);
        boothSeatRepository.deleteByBoothId(boothId);
    }

    private String validateSeat(String seat) {
        String normalized = seat == null ? "" : seat.trim().toUpperCase(Locale.ROOT);
        if (!SEATS.contains(normalized)) {
            throw new BusinessException(ErrorCode.BOOTH_SEAT_INVALID);
        }
        return normalized;
    }

    private Booth findEditableBooth(Long boothId, Long loginUserId) {
        Booth booth = boothRepository.findById(boothId)
                .filter(found -> !Boolean.TRUE.equals(found.getIsDeleted()))
                .orElseThrow(() -> new RuntimeException("부스를 찾을 수 없습니다."));
        if (!loginUserId.equals(booth.getUserId()) && !adminGuard.isAdmin(loginUserId)) {
            throw new BusinessException(ErrorCode.BOOTH_SEAT_FORBIDDEN);
        }
        return booth;
    }
}
