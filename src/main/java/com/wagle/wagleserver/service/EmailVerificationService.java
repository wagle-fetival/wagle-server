package com.wagle.wagleserver.service;

import com.wagle.wagleserver.entity.EmailVerification;
import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import com.wagle.wagleserver.repository.EmailVerificationRepository;
import com.wagle.wagleserver.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class EmailVerificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);
    private static final int EXPIRE_MINUTES = 5;

    private final EmailVerificationRepository emailVerificationRepository;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final SecureRandom random = new SecureRandom();

    public EmailVerificationService(EmailVerificationRepository emailVerificationRepository,
                                    EmailService emailService,
                                    UserRepository userRepository) {
        this.emailVerificationRepository = emailVerificationRepository;
        this.emailService = emailService;
        this.userRepository = userRepository;
    }

    public void sendCode(String email) {
        if (email == null || !email.endsWith("@gsm.hs.kr")) {
            throw new BusinessException(ErrorCode.EMAIL_DOMAIN_NOT_ALLOWED);
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATED);
        }

        String code = generateCode();

        EmailVerification verification = new EmailVerification();
        verification.setEmail(email);
        verification.setCode(code);
        verification.setExpiredAt(LocalDateTime.now().plusMinutes(EXPIRE_MINUTES));
        verification.setVerified(false);
        emailVerificationRepository.save(verification);

        try {
            emailService.sendVerificationEmail(email, code);
        } catch (MailException e) {
            log.error("인증 메일 발송 실패", e);
            emailVerificationRepository.delete(verification);
            throw new BusinessException(ErrorCode.MAIL_SEND_FAILED);
        }
    }

    @Transactional
    public boolean verifyCode(String email, String inputCode) {
        EmailVerification verification = emailVerificationRepository
                .findTopByEmailOrderByIdDesc(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.VERIFICATION_NOT_FOUND));

        if (verification.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_EXPIRED);
        }

        if (!verification.getCode().equals(inputCode)) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH);
        }

        verification.setVerified(true);
        emailVerificationRepository.save(verification);
        return true;
    }

    /** 가장 최근 인증 요청이 인증 완료 상태인지 */
    public boolean isVerified(String email) {
        return emailVerificationRepository.findTopByEmailOrderByIdDesc(email)
                .map(EmailVerification::isVerified)
                .orElse(false);
    }

    private String generateCode() {
        return String.valueOf(100000 + random.nextInt(900000)); // 6자리 숫자
    }
}
