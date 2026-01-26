package com.lge.winx.shared.paging;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Map;

@Slf4j
public class PageSortUtil {

    /**
     * 정렬 조건 검증 (허용된 필드 리스트 기반)
     * - WHITE LIST 검증 방식 - 검증만 진행 ( DB 컬럼을 그대로 받을 경우)
     */
    public static void validateSort(Pageable pageable, List<String> allowList) {
        pageable.getSort().forEach(order -> {
            log.info("Validate Property: {}, Direction: {}", order.getProperty(), order.getDirection());

            // 필드명 검증
            if (!allowList.contains(order.getProperty())) {
                throw new CustomApiException(BaseErrorCode.INVALID_ORDER_BY);
            }

            // 방향 검증
            if (!(order.getDirection().equals(Sort.Direction.ASC)
                    || order.getDirection().equals(Sort.Direction.DESC))) {
                throw new CustomApiException(BaseErrorCode.INVALID_ORDER_BY);
            }
        });
    }


    /**
     * Pageable 전체 변환
     * - Pageable 내 Sort.Order들을 변환
     * - 허용하는 컬럼 내에 있는지 확인하고, DB 컬럼으로 변경해주는 방식 (PARAMETER MAP )
     */
    public static Pageable validateSortAndConvertToDbColumn(Pageable pageable, Map<String, String> allowMap) {
        List<Sort.Order> convertedOrders = pageable.getSort()
                .stream()
                .map(order -> convertOrderToDbColumn(order, allowMap))
                .toList();

        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(convertedOrders)
        );
    }

    /**
     * 정렬 조건 검증 메서드
     * - 필드명 존재 여부
     * - ASC / DESC 방향 검증
     */
    public static void validateSortOrder(Sort.Order order, Map<String, String> allowMap) {
        log.debug("Validate Property: {}, Direction: {}", order.getProperty(), order.getDirection());

        // 컬럼 매핑 검증
        if (!allowMap.containsKey(order.getProperty())) {
            throw new CustomApiException(BaseErrorCode.INVALID_ORDER_BY);
        }

        // ASC/DESC 방향 검증
        if (!(order.getDirection().equals(Sort.Direction.ASC)
                || order.getDirection().equals(Sort.Direction.DESC))) {
            throw new CustomApiException(BaseErrorCode.INVALID_ORDER_BY);
        }
    }

    /**
     * DB 컬럼명으로 변환 메서드
     * - 검증이 끝난 Order를 변환
     */
    public static Sort.Order convertOrderToDbColumn(Sort.Order order, Map<String, String> allowMap) {
        validateSortOrder(order, allowMap); // 먼저 검증 실행
        String dbColumn = allowMap.get(order.getProperty());
        return new Sort.Order(order.getDirection(), dbColumn);
    }


}
