package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 프로필 사진 파일을 서버 디스크({app.upload.dir}/profile)에 저장/삭제한다.
 * - 파일 형식은 클라이언트가 보낸 이름/Content-Type이 아니라 파일 앞부분 바이트(시그니처)로 판별 (jpg, png, webp)
 * - 저장 파일명은 UUID로 새로 만들어 경로 조작을 막는다
 * - 응답/DB에는 공개 경로(/uploads/profile/{uuid}.{ext})만 저장
 */
@Component
public class ProfileImageStorage {

    public static final String PUBLIC_PREFIX = "/uploads/profile/";
    static final long MAX_SIZE = 5L * 1024 * 1024;

    private static final Logger log = LoggerFactory.getLogger(ProfileImageStorage.class);
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f\\-]{36}\\.(jpg|png|webp)$");

    private final Path profileDir;

    public ProfileImageStorage(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.profileDir = Path.of(uploadDir).toAbsolutePath().normalize().resolve("profile");
    }

    /** 검증 후 저장하고 공개 경로를 반환 */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PROFILE_IMAGE_EMPTY);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE);
        }
        String extension = detectExtension(file);
        String fileName = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(profileDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, profileDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("프로필 사진 저장 실패", e); // 500, 상세는 로그에만
        }
        return PUBLIC_PREFIX + fileName;
    }

    /** 이 서버가 저장한 파일(/uploads/profile/{uuid}.{ext})일 때만 삭제. 외부 URL 등은 무시 */
    public void delete(String publicPath) {
        if (publicPath == null || !publicPath.startsWith(PUBLIC_PREFIX)) {
            return;
        }
        String fileName = publicPath.substring(PUBLIC_PREFIX.length());
        if (!STORED_NAME.matcher(fileName).matches()) {
            return;
        }
        Path target = profileDir.resolve(fileName).normalize();
        if (!target.startsWith(profileDir)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("프로필 사진 파일 삭제 실패: {}", fileName, e); // 사용자 요청은 계속 진행
        }
    }

    private String detectExtension(MultipartFile file) {
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(12);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.PROFILE_IMAGE_INVALID_TYPE);
        }
        if (startsWith(head, 0, 0xFF, 0xD8, 0xFF)) {
            return "jpg";
        }
        if (startsWith(head, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "png";
        }
        if (startsWith(head, 0, 'R', 'I', 'F', 'F') && startsWith(head, 8, 'W', 'E', 'B', 'P')) {
            return "webp";
        }
        throw new BusinessException(ErrorCode.PROFILE_IMAGE_INVALID_TYPE);
    }

    private static boolean startsWith(byte[] data, int offset, int... signature) {
        if (data.length < offset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((data[offset + i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    Path profileDir() {
        return profileDir;
    }
}
