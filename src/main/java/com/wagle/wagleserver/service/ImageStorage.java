package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * 업로드한 이미지 파일을 서버 디스크({app.upload.dir}/{folder})에 저장/삭제하는 공통 코드.
 * - 파일 형식은 클라이언트가 보낸 이름/Content-Type이 아니라 파일 앞부분 바이트(시그니처)로 판별 (jpg, png, webp)
 * - 저장 파일명은 UUID로 새로 만들어 경로 조작을 막는다
 * - 응답/DB에는 공개 경로(/uploads/{folder}/{uuid}.{ext})만 저장
 */
public abstract class ImageStorage {

    static final long MAX_SIZE = 5L * 1024 * 1024;

    private static final Logger log = LoggerFactory.getLogger(ImageStorage.class);
    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f\\-]{36}\\.(jpg|png|webp)$");

    private final Path dir;
    private final String publicPrefix;
    private final ErrorCode emptyError;
    private final ErrorCode invalidTypeError;

    protected ImageStorage(String uploadDir, String folder, ErrorCode emptyError, ErrorCode invalidTypeError) {
        this.dir = Path.of(uploadDir).toAbsolutePath().normalize().resolve(folder);
        this.publicPrefix = "/uploads/" + folder + "/";
        this.emptyError = emptyError;
        this.invalidTypeError = invalidTypeError;
    }

    /** 검증 후 저장하고 공개 경로를 반환 */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(emptyError);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE);
        }
        String extension = detectExtension(file);
        String fileName = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("이미지 저장 실패", e); // 500, 상세는 로그에만
        }
        return publicPrefix + fileName;
    }

    /** 이 서버가 저장한 파일(/uploads/{folder}/{uuid}.{ext})일 때만 삭제. 외부 URL 등은 무시 */
    public void delete(String publicPath) {
        if (publicPath == null || !publicPath.startsWith(publicPrefix)) {
            return;
        }
        String fileName = publicPath.substring(publicPrefix.length());
        if (!STORED_NAME.matcher(fileName).matches()) {
            return;
        }
        Path target = dir.resolve(fileName).normalize();
        if (!target.startsWith(dir)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("이미지 파일 삭제 실패: {}", fileName, e); // 사용자 요청은 계속 진행
        }
    }

    private String detectExtension(MultipartFile file) {
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(12);
        } catch (IOException e) {
            throw new BusinessException(invalidTypeError);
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
        throw new BusinessException(invalidTypeError);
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

    Path dir() {
        return dir;
    }
}
