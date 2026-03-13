package com.lge.winx.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AttachmentTypeCodeTest {

    @Test
    @DisplayName("fromCode returns matching attachment type")
    void fromCode_returnsMatchingType() {
        AttachmentTypeCode typeCode = AttachmentTypeCode.fromCode("01");

        assertEquals(AttachmentTypeCode.BUSINESS_CARD_IMAGE, typeCode);
        assertEquals(2L * 1024 * 1024, typeCode.getMaxFileSizeBytes());
        assertTrue(typeCode.getAllowedFileTypes().contains(FileTypeCode.PNG));
        assertTrue(typeCode.getAllowedFileTypes().contains(FileTypeCode.WEBP));
    }

    @Test
    @DisplayName("fromCode returns null when code is blank")
    void fromCode_blankReturnsNull() {
        assertNull(AttachmentTypeCode.fromCode(" "));
        assertNull(AttachmentTypeCode.fromCode(null));
    }

    @Test
    @DisplayName("fromCode throws when code is unknown")
    void fromCode_unknownThrows() {
        assertThrows(IllegalArgumentException.class, () -> AttachmentTypeCode.fromCode("99"));
    }
}