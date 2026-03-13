package com.lge.winx.fx.application.common;

import com.lge.winx.fx.api.dto.FxRateManageItemRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.ExchangeRateCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * FX Rate 관리 저장 공통 로직.
 * id 있으면 UPDATE, 없으면 INSERT. exchangeTypeCode는 항상 01.
 * reg_id/upd_id는 contextInfo 사용, 없으면 SYSTEM.
 */
@Component
@RequiredArgsConstructor
public class FxRateManageCommandWriter {

    private static final String SYSTEM_USER = "SYSTEM";

    private final ExchangeRateCommandPort exchangeRateCommandPort;
    private final FxRateManageValidator fxRateManageValidator;
    private final FxRateManageQueryReader fxRateManageQueryReader;

    /**
     * 항목 목록 저장 후 조회 응답 반환.
     * 통화쌍 중복·허용 쌍 검증 후, id 유무에 따라 update/insert.
     */
    public FxRateManageQueryResponse saveManageRates(int year, Long nodeBusinessId, List<FxRateManageItemRequest> items) {
        fxRateManageValidator.validateNoDuplicatePairs(items);
        String exchangeTypeCode = FxRateManageValidator.getDefaultExchangeType();
        String userId = resolveUserId();
        for (FxRateManageItemRequest item : items) {
            fxRateManageValidator.validatePair(item.getFromCurrencyCode(), item.getToCurrencyCode());
            if (item.getId() != null) {
                ExchangeRate existing = exchangeRateCommandPort.findById(item.getId())
                        .orElseThrow(() -> new IllegalArgumentException("exchange_rate를 찾을 수 없습니다. id=" + item.getId()));
                mapItemToEntity(item, existing, year, nodeBusinessId, exchangeTypeCode);
                existing.setUpdId(userId);
                existing.setUpdDtm(AppClock.nowDateTime());
                exchangeRateCommandPort.save(existing);
            } else {
                ExchangeRate created = toNewEntity(item, year, nodeBusinessId, exchangeTypeCode, userId);
                exchangeRateCommandPort.save(created);
            }
        }
        return fxRateManageQueryReader.getManageRates(year, nodeBusinessId);
    }

    /** contextInfo에서 사용자 ID 조회, 없거나 비어 있으면 SYSTEM */
    private String resolveUserId() {
        try {
            String id = ContextInfoUtil.getContextMemberNoToString();
            return (id != null && !id.isBlank()) ? id : SYSTEM_USER;
        } catch (Exception e) {
            return SYSTEM_USER;
        }
    }

    private static void mapItemToEntity(FxRateManageItemRequest item, ExchangeRate entity,
                                       int year, Long nodeBusinessId, String exchangeTypeCode) {
        entity.setYear(year);
        entity.setNodeBusinessId(nodeBusinessId);
        entity.setFromCurrencyCode(normalizeCurrencyCode(item.getFromCurrencyCode()));
        entity.setToCurrencyCode(normalizeCurrencyCode(item.getToCurrencyCode()));
        entity.setExchangeTypeCode(exchangeTypeCode);
        entity.setJan(item.getJan()); entity.setFeb(item.getFeb()); entity.setMar(item.getMar());
        entity.setApr(item.getApr()); entity.setMay(item.getMay()); entity.setJun(item.getJun());
        entity.setJul(item.getJul()); entity.setAug(item.getAug()); entity.setSep(item.getSep());
        entity.setOct(item.getOct()); entity.setNov(item.getNov()); entity.setDec(item.getDec());
    }

    private static ExchangeRate toNewEntity(FxRateManageItemRequest item, int year, Long nodeBusinessId,
                                            String exchangeTypeCode, String regId) {
        LocalDateTime now = AppClock.nowDateTime();
        ExchangeRate e = new ExchangeRate();
        e.setYear(year);
        e.setNodeBusinessId(nodeBusinessId);
        e.setFromCurrencyCode(normalizeCurrencyCode(item.getFromCurrencyCode()));
        e.setToCurrencyCode(normalizeCurrencyCode(item.getToCurrencyCode()));
        e.setExchangeTypeCode(exchangeTypeCode);
        e.setJan(item.getJan()); e.setFeb(item.getFeb()); e.setMar(item.getMar());
        e.setApr(item.getApr()); e.setMay(item.getMay()); e.setJun(item.getJun());
        e.setJul(item.getJul()); e.setAug(item.getAug()); e.setSep(item.getSep());
        e.setOct(item.getOct()); e.setNov(item.getNov()); e.setDec(item.getDec());
        e.setRegId(regId);
        e.setRegDtm(now);
        return e;
    }

    private static String normalizeCurrencyCode(String code) {
        return code != null ? code.trim().toUpperCase() : null;
    }
}
