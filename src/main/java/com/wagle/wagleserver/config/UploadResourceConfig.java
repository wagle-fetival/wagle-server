package com.wagle.wagleserver.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.util.List;

/** 업로드한 이미지를 /uploads/{폴더}/** 주소로 제공 (아래 PUBLIC_FOLDERS만 공개) */
@Configuration
public class UploadResourceConfig implements WebMvcConfigurer {

    private static final List<String> PUBLIC_FOLDERS = List.of("profile", "booth-poster");

    private final Path uploadRoot;

    public UploadResourceConfig(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        for (String folder : PUBLIC_FOLDERS) {
            // 폴더가 아직 없어도 디렉터리로 인식되도록 끝에 /를 붙인다
            String location = uploadRoot.resolve(folder).toUri().toString();
            registry.addResourceHandler("/uploads/" + folder + "/**")
                    .addResourceLocations(location.endsWith("/") ? location : location + "/");
        }
    }
}
