package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.Booth;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.BoothRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 부스 포스터 등록/교체/삭제. 부스를 등록한 본인과 관리자만 가능 (부스 비밀번호는 확인하지 않음) */
@Service
public class BoothPosterService {

    private final BoothRepository boothRepository;
    private final BoothPosterStorage storage;
    private final AdminGuard adminGuard;

    public BoothPosterService(BoothRepository boothRepository, BoothPosterStorage storage, AdminGuard adminGuard) {
        this.boothRepository = boothRepository;
        this.storage = storage;
        this.adminGuard = adminGuard;
    }

    /** 새 포스터 저장 후 posterUrl 교체. DB 반영이 끝난 뒤에 기존 파일을 지운다 */
    public Booth update(Long boothId, MultipartFile file, Long loginUserId) {
        Booth booth = findEditableBooth(boothId, loginUserId);
        String oldPath = booth.getPosterUrl();
        String newPath = storage.store(file);

        booth.setPosterUrl(newPath);
        Booth saved;
        try {
            saved = boothRepository.save(booth);
        } catch (RuntimeException e) {
            storage.delete(newPath); // DB 반영 실패 시 방금 올린 파일 정리
            throw e;
        }
        storage.delete(oldPath);
        return saved;
    }

    /** posterUrl을 null로 바꾸고 파일 삭제. 포스터가 없어도 그대로 성공 */
    public Booth delete(Long boothId, Long loginUserId) {
        Booth booth = findEditableBooth(boothId, loginUserId);
        String oldPath = booth.getPosterUrl();
        booth.setPosterUrl(null);
        Booth saved = boothRepository.save(booth);
        storage.delete(oldPath);
        return saved;
    }

    private Booth findEditableBooth(Long boothId, Long loginUserId) {
        Booth booth = boothRepository.findById(boothId)
                .filter(found -> !Boolean.TRUE.equals(found.getIsDeleted()))
                .orElseThrow(() -> new RuntimeException("부스를 찾을 수 없습니다."));
        if (!loginUserId.equals(booth.getUserId()) && !adminGuard.isAdmin(loginUserId)) {
            throw new BusinessException(ErrorCode.BOOTH_POSTER_FORBIDDEN);
        }
        return booth;
    }
}
