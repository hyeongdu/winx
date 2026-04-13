package com.lge.winx.biz.measure.coststructure.application.helper;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountInfoEnrichHelper {

    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    /**
     * CostStructureMeasureData 목록의 account2Code 기준으로 MeasureAccount를 조회하여
     * account2Name, account1Code, account1Name을 enrichment한 새 목록을 반환한다.
     */
    public List<CostStructureMeasureData> enrich(List<CostStructureMeasureData> dataList, String lang) {
        Set<String> account2Codes = dataList.stream()
                .map(CostStructureMeasureData::getAccount2Code)
                .filter(c -> c != null && !c.isBlank())
                .collect(Collectors.toSet());

        Map<String, MeasureAccount> account2Map = lookUpCodeQueryPort.findMeasureAccountsByCodes(account2Codes);

        Set<String> parentCodes = account2Map.values().stream()
                .filter(a -> a.getParentCode() != null)
                .map(MeasureAccount::getParentCode)
                .collect(Collectors.toSet());

        Map<String, MeasureAccount> parentMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(parentCodes);

        Map<String, MeasureAccount> accountMap = new LinkedHashMap<>(account2Map);
        accountMap.putAll(parentMap);

        return dataList.stream().map(data -> {
            String code2 = data.getAccount2Code();
            MeasureAccount acc2 = accountMap.get(code2);

            if (acc2 == null) {
                throw new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND);
            }
            if (acc2.getParentCode() == null) {
                throw new CustomApiException(BaseErrorCode.LOOKUP_ACCOUNT_PARENT_REQUIRED);
            }

            String account2Name = resolveAccountName(acc2, lang);
            Integer account2SortOrder = acc2.getSortOrder();
            String account1Code = acc2.getParentCode();
            MeasureAccount acc1 = accountMap.get(account1Code);
            String account1Name = resolveAccountName(acc1, lang);
            Integer account1SortOrder = acc1 != null ? acc1.getSortOrder() : null;

            return data.withAccountInfo(account2Name, account2SortOrder, account1Code, account1Name, account1SortOrder);
        }).toList();
    }

    private String resolveAccountName(MeasureAccount account, String lang) {
        if (account == null) return null;
        if ("en".equalsIgnoreCase(lang) && account.getNameEn() != null && !account.getNameEn().isBlank()) {
            return account.getNameEn();
        }
        return account.getName();
    }
}
