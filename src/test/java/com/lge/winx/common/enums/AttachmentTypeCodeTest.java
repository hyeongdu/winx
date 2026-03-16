package com.lge.winx.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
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
    @DisplayName("fromCode throws when code is blank")
    void fromCode_blankThrows() {
        CustomApiException blankException =
                assertThrows(CustomApiException.class, () -> AttachmentTypeCode.fromCode(" "));
        CustomApiException nullException =
                assertThrows(CustomApiException.class, () -> AttachmentTypeCode.fromCode(null));

        assertEquals(BaseErrorCode.ATTACHMENT_TYPE_CODE_INVALID, blankException.getErrorCode());
        assertEquals(BaseErrorCode.ATTACHMENT_TYPE_CODE_INVALID, nullException.getErrorCode());
    }

    @Test
    @DisplayName("fromCode throws when code is unknown")
    void fromCode_unknownThrows() {
        CustomApiException exception =
                assertThrows(CustomApiException.class, () -> AttachmentTypeCode.fromCode("99"));

        assertEquals(BaseErrorCode.ATTACHMENT_TYPE_CODE_INVALID, exception.getErrorCode());
    }
}
