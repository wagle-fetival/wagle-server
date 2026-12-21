package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.BadWording;
import com.wagle.wagleserver.repository.BadWordingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class BadWordingService {

    private final BadWordingRepository badWordingRepository;

    public BadWordingService(BadWordingRepository badWordingRepository) {
        this.badWordingRepository = badWordingRepository;
    }

    /**
     * 욕설 감지 기록. 감지 직후 요청은 예외로 끝나므로, 호출한 쪽 트랜잭션이 롤백돼도 기록은 남도록 별도 트랜잭션으로 저장.
     * messageId는 메시지를 저장하기 전에 차단하므로 null.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public BadWording record(Long userId, String detectedWord, String action) {
        BadWording badWording = new BadWording();
        badWording.setUserId(userId);
        badWording.setDetactedWord(detectedWord);
        badWording.setAction(action);
        return badWordingRepository.save(badWording);
    }

    public BadWording createBadWording(BadWording badWording) {
        return badWordingRepository.save(badWording);
    }

    public List<BadWording> getAllBadWordings() {
        return badWordingRepository.findAll();
    }

    public Optional<BadWording> getBadWording(Long id) {
        return badWordingRepository.findById(id);
    }

    public void deleteBadWording(Long id) {
        badWordingRepository.deleteById(id);
    }
}