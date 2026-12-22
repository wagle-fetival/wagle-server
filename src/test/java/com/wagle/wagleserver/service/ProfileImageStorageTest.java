package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.BusinessException;
import com.wagle.wagleserver.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProfileImageStorageTest {

    static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1};
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
    static final byte[] WEBP = {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};

    @TempDir
    Path uploadDir;
    private ProfileImageStorage storage;

    @BeforeEach
    void setUp() {
        storage = new ProfileImageStorage(uploadDir.toString());
    }

    @Test
    void jpg_png_webp는_UUID_파일명으로_저장하고_공개경로_반환() throws Exception {
        String jpg = storage.store(file("me.jpeg", JPG));
        String png = storage.store(file("me.png", PNG));
        String webp = storage.store(file("me.webp", WEBP));

        assertThat(jpg).matches("/uploads/profile/[0-9a-f-]{36}\\.jpg");
        assertThat(png).endsWith(".png");
        assertThat(webp).endsWith(".webp");
        assertThat(Files.readAllBytes(stored(jpg))).isEqualTo(JPG);
    }

    @Test
    void 확장자가_아니라_내용으로_판별() {
        // 이름은 .png지만 내용은 jpg → jpg로 저장
        assertThat(storage.store(file("fake.png", JPG))).endsWith(".jpg");
        // 이름은 .jpg지만 내용은 텍스트/스크립트 → 거부
        assertError(() -> storage.store(file("evil.jpg", "<script>alert(1)</script>".getBytes())),
                ErrorCode.PROFILE_IMAGE_INVALID_TYPE);
        // GIF 등 허용하지 않는 이미지
        assertError(() -> storage.store(file("a.gif", "GIF89a......".getBytes())), ErrorCode.PROFILE_IMAGE_INVALID_TYPE);
    }

    @Test
    void 클라이언트_파일명의_경로는_사용하지_않음() throws Exception {
        String path = storage.store(file("../../etc/passwd.jpg", JPG));

        assertThat(path).doesNotContain("..").doesNotContain("passwd");
        try (var files = Files.list(storage.profileDir())) {
            assertThat(files).hasSize(1);
        }
    }

    @Test
    void 빈_파일이나_없으면_PROFILE_IMAGE_EMPTY() {
        assertError(() -> storage.store(file("a.jpg", new byte[0])), ErrorCode.PROFILE_IMAGE_EMPTY);
        assertError(() -> storage.store(null), ErrorCode.PROFILE_IMAGE_EMPTY);
    }

    @Test
    void 용량_5MB_초과는_FILE_TOO_LARGE() {
        byte[] big = new byte[(int) ProfileImageStorage.MAX_SIZE + 1];
        System.arraycopy(JPG, 0, big, 0, JPG.length);
        assertError(() -> storage.store(file("big.jpg", big)), ErrorCode.FILE_TOO_LARGE);
    }

    @Test
    void 삭제는_저장한_파일만_외부_URL이나_경로조작은_무시() throws Exception {
        Path outside = Files.writeString(uploadDir.resolve("secret.txt"), "keep");
        String saved = storage.store(file("me.jpg", JPG));

        storage.delete("https://example.com/a.jpg");
        storage.delete("/uploads/profile/../secret.txt");
        storage.delete(null);
        assertThat(outside).exists();
        assertThat(stored(saved)).exists();

        storage.delete(saved);
        assertThat(stored(saved)).doesNotExist();
    }

    private Path stored(String publicPath) {
        return storage.profileDir().resolve(publicPath.substring(ProfileImageStorage.PUBLIC_PREFIX.length()));
    }

    private MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("file", name, "image/jpeg", content);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }
}
