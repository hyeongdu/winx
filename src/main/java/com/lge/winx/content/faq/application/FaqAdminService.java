package com.lge.winx.content.faq.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.syslog.application.port.FaqSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.content.faq.api.dto.CreateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.CreateFaqRequest;
import com.lge.winx.content.faq.api.dto.FaqCategoryCommandResponse;
import com.lge.winx.content.faq.api.dto.FaqCommandResponse;
import com.lge.winx.content.faq.api.dto.UpdateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.UpdateFaqRequest;
import com.lge.winx.content.faq.application.port.FaqAdminUseCase;
import com.lge.winx.content.faq.persistence.entity.Faq;
import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import com.lge.winx.content.faq.persistence.port.FaqCategoryCommandPort;
import com.lge.winx.content.faq.persistence.port.FaqCategoryQueryPort;
import com.lge.winx.content.faq.persistence.port.FaqCommandPort;
import com.lge.winx.content.faq.persistence.port.FaqQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FaqAdminService implements FaqAdminUseCase {

    private static final String CATEGORY_CODE_PREFIX = "C";
    private static final int CATEGORY_CODE_DIGITS = 4;
    private static final int CATEGORY_NAME_MAX_LENGTH = 100;
    private static final int QUESTION_MAX_LENGTH = 500;
    private static final int ANSWER_MAX_LENGTH = 5000;

    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserExistenceUseCase userExistenceUseCase;
    private final FaqCategoryQueryPort faqCategoryQueryPort;
    private final FaqCategoryCommandPort faqCategoryCommandPort;
    private final FaqQueryPort faqQueryPort;
    private final FaqCommandPort faqCommandPort;
    private final FaqSystemLogUseCase faqSystemLogUseCase;

    @Transactional
    @Override
    public FaqCategoryCommandResponse createCategory(CreateFaqCategoryRequest request) {
        Long userId = validateAdminAndGetUserId();
        LocalDateTime now = AppClock.nowDateTime();
        String actorId = String.valueOf(userId);
        String normalizedName = normalizeAndValidateCategoryName(request.getName());

        if (faqCategoryQueryPort.existsByName(normalizedName)) {
            throw new CustomApiException(BaseErrorCode.FAQ_CATEGORY_DUPLICATE_NAME);
        }

        FaqCategory saved = saveCategoryWithGeneratedCode(normalizedName, actorId, now);
        return FaqCategoryCommandResponse.of(
                saved.getCode(),
                saved.getName(),
                saved.getRegDtm(),
                saved.getUpdDtm());
    }

    @Transactional
    @Override
    public FaqCategoryCommandResponse updateCategory(String categoryCode, UpdateFaqCategoryRequest request) {
        Long userId = validateAdminAndGetUserId();
        LocalDateTime now = AppClock.nowDateTime();
        String actorId = String.valueOf(userId);
        String normalizedName = normalizeAndValidateCategoryName(request.getName());

        FaqCategory category = faqCategoryQueryPort.findById(categoryCode)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.FAQ_CATEGORY_NOT_FOUND));

        if (faqCategoryQueryPort.existsByNameAndCodeNot(normalizedName, categoryCode)) {
            throw new CustomApiException(BaseErrorCode.FAQ_CATEGORY_DUPLICATE_NAME);
        }

        try {
            category.updateName(normalizedName, actorId, now);
            faqCategoryCommandPort.flush();
        } catch (DataIntegrityViolationException e) {
            throw new CustomApiException(BaseErrorCode.FAQ_CATEGORY_DUPLICATE_NAME);
        }

        return FaqCategoryCommandResponse.of(
                category.getCode(),
                category.getName(),
                category.getRegDtm(),
                category.getUpdDtm());
    }

    @Transactional
    @Override
    public void deleteCategory(String categoryCode) {
        validateAdminAndGetUserId();

        FaqCategory category = faqCategoryQueryPort.findById(categoryCode)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.FAQ_CATEGORY_NOT_FOUND));

        List<Faq> faqs = faqQueryPort.findAllByCategoryCode(categoryCode);
        faqCategoryCommandPort.delete(category);
        for (Faq faq : faqs) {
            faqSystemLogUseCase.save(SystemLogActionTypeCode.DELETE, faq.getQuestion());
        }
    }

    @Transactional
    @Override
    public FaqCommandResponse createFaq(CreateFaqRequest request) {
        Long userId = validateAdminAndGetUserId();
        LocalDateTime now = AppClock.nowDateTime();
        String actorId = String.valueOf(userId);
        String categoryCode = validateCategoryCode(request.getFaqCategoryCode());
        String question = normalizeAndValidateQuestion(request.getQuestion());
        String answer = normalizeAndValidateAnswer(request.getAnswer());

        Faq saved = faqCommandPort.save(Faq.create(categoryCode, question, answer, actorId, now));
        faqSystemLogUseCase.save(SystemLogActionTypeCode.CREATE, question);

        return FaqCommandResponse.of(
                saved.getId(),
                saved.getFaqCategoryCode(),
                saved.getQuestion(),
                saved.getAnswer(),
                saved.getRegDtm(),
                saved.getUpdDtm());
    }

    @Transactional
    @Override
    public FaqCommandResponse updateFaq(Long faqId, UpdateFaqRequest request) {
        Long userId = validateAdminAndGetUserId();
        LocalDateTime now = AppClock.nowDateTime();
        String actorId = String.valueOf(userId);
        Faq faq = faqQueryPort.findById(faqId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.FAQ_NOT_FOUND));

        String categoryCode = validateCategoryCode(request.getFaqCategoryCode());
        String question = normalizeAndValidateQuestion(request.getQuestion());
        String answer = normalizeAndValidateAnswer(request.getAnswer());

        faq.update(categoryCode, question, answer, actorId, now);
        faqSystemLogUseCase.save(SystemLogActionTypeCode.UPDATE, question);

        return FaqCommandResponse.of(
                faq.getId(),
                faq.getFaqCategoryCode(),
                faq.getQuestion(),
                faq.getAnswer(),
                faq.getRegDtm(),
                faq.getUpdDtm());
    }

    @Transactional
    @Override
    public void deleteFaq(Long faqId) {
        validateAdminAndGetUserId();

        Faq faq = faqQueryPort.findById(faqId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.FAQ_NOT_FOUND));

        faqCommandPort.delete(faq);
        faqSystemLogUseCase.save(SystemLogActionTypeCode.DELETE, faq.getQuestion());
    }

    private String validateCategoryCode(String categoryCode) {
        String normalized = normalize(categoryCode);
        if (normalized.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "faqCategoryCode must not be blank.");
        }
        if (!faqCategoryQueryPort.existsById(normalized)) {
            throw new CustomApiException(BaseErrorCode.FAQ_CATEGORY_NOT_FOUND);
        }
        return normalized;
    }

    private String normalizeAndValidateCategoryName(String name) {
        String normalized = normalize(name);
        validateRequiredLength(normalized, CATEGORY_NAME_MAX_LENGTH, "category name");
        return normalized;
    }

    private String normalizeAndValidateQuestion(String question) {
        String normalized = normalize(question);
        validateRequiredLength(normalized, QUESTION_MAX_LENGTH, "question");
        return normalized;
    }

    private String normalizeAndValidateAnswer(String answer) {
        String normalized = normalize(answer);
        validateRequiredLength(normalized, ANSWER_MAX_LENGTH, "answer");
        return normalized;
    }

    private void validateRequiredLength(String value, int maxLength, String fieldName) {
        if (value.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, fieldName + " must not be blank.");
        }
        if (value.length() > maxLength) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    fieldName + " must be less than or equal to " + maxLength + " characters.");
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private FaqCategory saveCategoryWithGeneratedCode(String categoryName, String actorId, LocalDateTime now) {
        try {
            return faqCategoryCommandPort.saveAndFlush(
                    FaqCategory.create(generateNextCategoryCode(), categoryName, actorId, now));
        } catch (DataIntegrityViolationException e) {
            if (faqCategoryQueryPort.existsByName(categoryName)) {
                throw new CustomApiException(BaseErrorCode.FAQ_CATEGORY_DUPLICATE_NAME);
            }
            throw new CustomApiException(BaseErrorCode.FAQ_CATEGORY_CODE_GENERATION_FAILED);
        }
    }

    private String generateNextCategoryCode() {
        int nextNumber = faqCategoryQueryPort.findTopByCodePrefix(CATEGORY_CODE_PREFIX)
                .map(FaqCategory::getCode)
                .map(this::extractCategorySequence)
                .orElse(0) + 1;

        return CATEGORY_CODE_PREFIX + String.format("%0" + CATEGORY_CODE_DIGITS + "d", nextNumber);
    }

    private int extractCategorySequence(String code) {
        if (code == null || code.length() <= CATEGORY_CODE_PREFIX.length()) {
            return 0;
        }
        try {
            return Integer.parseInt(code.substring(CATEGORY_CODE_PREFIX.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Long validateAdminAndGetUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }

        User user = userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.FAQ_ADMIN_USER_NOT_FOUND));
        if (!userBusinessRoleQueryUseCase.isSystemAdmin(userId)) {
            throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
        }

        return userId;
    }
}
