package com.lge.winx.biz.measure.coststructure.application;


import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.application.ExchangeRateQueryService;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Slf4j
@SpringBootTest
public class CostTest {


    @Autowired
    private ExchangeRateQueryService exchangeRateQueryService;



    @Test
    void test() {

        ExchangeRateQueryRequest request = ExchangeRateQueryRequest.builder()
                .nodeBusinessId(1L)        // null 입력 시 전체 조회
                .startYear(2023)
                .endYear(2023)
                .fromCurrency(CurrencyCode.USD)
                .toCurrency(CurrencyCode.KRW)
                .build();

        log.info("{}",exchangeRateQueryService.getExchangeRates(request).getByYear());
    }
}
