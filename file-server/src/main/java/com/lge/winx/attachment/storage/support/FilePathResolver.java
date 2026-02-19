package com.lge.winx.attachment.storage.support;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class FilePathResolver {

    public String resolveRelativeKey(String attachTypeCode, String storedFileName) {
        LocalDate now = LocalDate.now();
        return String.format(
                "%s/%d/%02d/%s",
                attachTypeCode,
                now.getYear(),
                now.getMonthValue(),
                storedFileName
        );
    }
}
