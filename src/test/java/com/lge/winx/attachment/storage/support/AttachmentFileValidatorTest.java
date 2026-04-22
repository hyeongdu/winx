package com.lge.winx.attachment.storage.support;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class AttachmentFileValidatorTest {

    private final AttachmentFileValidator validator = new AttachmentFileValidator(
            List.of(new ImageContentValidator(), new DocumentContentValidator()),
            new FileHeaderReader());

    @Test
    @DisplayName("valid business card png file passes validation")
    void validate_validPng() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "card.png",
                "image/png",
                validPngBytes(32));

        assertDoesNotThrow(() -> validator.validate(file, "png", AttachmentTypeCode.BUSINESS_CARD_IMAGE));
    }

    @Test
    @DisplayName("jpeg alias passes validation when extension is jpeg and signature is jpg family")
    void validate_jpegAlias() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "card.jpeg",
                "image/jpeg",
                validJpgBytes(32));

        assertDoesNotThrow(() -> validator.validate(file, "jpeg", AttachmentTypeCode.BUSINESS_CARD_IMAGE));
    }

    @Test
    @DisplayName("empty file is rejected")
    void validate_emptyFile() {
        MultipartFile file = new MockMultipartFile("image", "card.png", "image/png", new byte[0]);

        CustomApiException exception = assertThrows(
                CustomApiException.class,
                () -> validator.validate(file, "png", AttachmentTypeCode.BUSINESS_CARD_IMAGE));

        assertEquals(BaseErrorCode.ATTACHMENT_FILE_REQUIRED, exception.getErrorCode());
    }

    @Test
    @DisplayName("unsupported extension is rejected")
    void validate_unsupportedExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "card.gif",
                "image/gif",
                new byte[]{'G', 'I', 'F', '8'});

        CustomApiException exception = assertThrows(
                CustomApiException.class,
                () -> validator.validate(file, "gif", AttachmentTypeCode.BUSINESS_CARD_IMAGE));

        assertEquals(BaseErrorCode.ATTACHMENT_UNSUPPORTED_EXTENSION, exception.getErrorCode());
    }

    @Test
    @DisplayName("file larger than policy limit is rejected")
    void validate_overSize() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "card.png",
                "image/png",
                validPngBytes((int) AttachmentTypeCode.BUSINESS_CARD_IMAGE.getMaxFileSizeBytes() + 1));

        CustomApiException exception = assertThrows(
                CustomApiException.class,
                () -> validator.validate(file, "png", AttachmentTypeCode.BUSINESS_CARD_IMAGE));

        assertEquals(BaseErrorCode.ATTACHMENT_FILE_SIZE_EXCEEDED, exception.getErrorCode());
    }

    @Test
    @DisplayName("declared mime type mismatch is rejected for image")
    void validate_invalidMimeType() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "card.png",
                "image/jpeg",
                validPngBytes(32));

        CustomApiException exception = assertThrows(
                CustomApiException.class,
                () -> validator.validate(file, "png", AttachmentTypeCode.BUSINESS_CARD_IMAGE));

        assertEquals(BaseErrorCode.ATTACHMENT_UNSUPPORTED_CONTENT_TYPE, exception.getErrorCode());
    }

    @Test
    @DisplayName("file signature mismatch is rejected")
    void validate_invalidSignature() {
        MockMultipartFile file = new MockMultipartFile(
                "image",
                "card.png",
                "image/png",
                validJpgBytes(32));

        CustomApiException exception = assertThrows(
                CustomApiException.class,
                () -> validator.validate(file, "png", AttachmentTypeCode.BUSINESS_CARD_IMAGE));

        assertEquals(BaseErrorCode.ATTACHMENT_SIGNATURE_MISMATCH, exception.getErrorCode());
    }

    @Test
    @DisplayName("valid zip file passes validation for notice")
    void validate_validZip() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notice.zip",
                "application/zip",
                validZipBytes(32));

        assertDoesNotThrow(() -> validator.validate(file, "zip", AttachmentTypeCode.NOTICE));
    }

    private byte[] validPngBytes(int size) {
        byte[] bytes = new byte[Math.max(size, 8)];
        bytes[0] = (byte) 0x89;
        bytes[1] = 0x50;
        bytes[2] = 0x4E;
        bytes[3] = 0x47;
        bytes[4] = 0x0D;
        bytes[5] = 0x0A;
        bytes[6] = 0x1A;
        bytes[7] = 0x0A;
        return bytes;
    }

    private byte[] validJpgBytes(int size) {
        byte[] bytes = new byte[Math.max(size, 3)];
        bytes[0] = (byte) 0xFF;
        bytes[1] = (byte) 0xD8;
        bytes[2] = (byte) 0xFF;
        return bytes;
    }

    private byte[] validZipBytes(int size) {
        byte[] bytes = new byte[Math.max(size, 4)];
        bytes[0] = 0x50; // P
        bytes[1] = 0x4B; // K
        bytes[2] = 0x03;
        bytes[3] = 0x04;
        return bytes;
    }
}
