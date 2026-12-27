package com.wagle.wagleserver.service;

import com.wagle.wagleserver.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 부스 포스터 저장소. {app.upload.dir}/booth-poster 폴더, 공개 경로 /uploads/booth-poster/ */
@Component
public class BoothPosterStorage extends ImageStorage {

    public BoothPosterStorage(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        super(uploadDir, "booth-poster", ErrorCode.BOOTH_POSTER_EMPTY, ErrorCode.BOOTH_POSTER_INVALID_TYPE);
    }
}
