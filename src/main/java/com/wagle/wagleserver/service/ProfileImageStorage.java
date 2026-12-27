package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 프로필 사진 저장소. {app.upload.dir}/profile 폴더, 공개 경로 /uploads/profile/ */
@Component
public class ProfileImageStorage extends ImageStorage {

    public static final String PUBLIC_PREFIX = "/uploads/profile/";

    public ProfileImageStorage(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        super(uploadDir, "profile", ErrorCode.PROFILE_IMAGE_EMPTY, ErrorCode.PROFILE_IMAGE_INVALID_TYPE);
    }
}
