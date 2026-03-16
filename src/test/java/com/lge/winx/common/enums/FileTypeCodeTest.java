package com.lge.winx.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FileTypeCodeTest {

    @Test
    @DisplayName("fromExtension is case-insensitive")
    void fromExtension_caseInsensitive() {
        assertEquals(FileTypeCode.PNG, FileTypeCode.fromExtension("PNG").orElseThrow());
        assertEquals(FileTypeCode.JPEG, FileTypeCode.fromExtension("jpeg").orElseThrow());
        assertTrue(FileTypeCode.fromExtension(" ").isEmpty());
    }

    @Test
    @DisplayName("matchesMimeType compares declared mime type")
    void matchesMimeType() {
        assertTrue(FileTypeCode.WEBP.matchesMimeType("image/webp"));
        assertTrue(FileTypeCode.JPG.matchesMimeType("IMAGE/JPEG"));
        assertFalse(FileTypeCode.PNG.matchesMimeType("image/jpeg"));
    }

    @Test
    @DisplayName("jpg and jpeg are treated as the same signature family")
    void isSameSignatureFamily_jpegAlias() {
        assertTrue(FileTypeCode.JPG.isSameSignatureFamily(FileTypeCode.JPEG));
        assertTrue(FileTypeCode.JPEG.isSameSignatureFamily(FileTypeCode.JPG));
        assertFalse(FileTypeCode.PNG.isSameSignatureFamily(FileTypeCode.JPG));
    }
}
