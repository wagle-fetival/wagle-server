package com.wagle.wagleserver.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/** 업로드한 프로필 사진을 /uploads/profile/** 주소로 제공 (profile 폴더만 공개) */
@Configuration
public class UploadResourceConfig implements WebMvcConfigurer {

    private final Path profileDir;

    public UploadResourceConfig(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.profileDir = Path.of(uploadDir).toAbsolutePath().normalize().resolve("profile");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/profile/**")
                .addResourceLocations(profileDir.toUri().toString());
    }
}
