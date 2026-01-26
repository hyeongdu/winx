package com.lge.winx.shared.paging;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.stream.Collectors;

public class PagingUtil {


    /**
     * Page 객체에서 PageInfo 생성
     */
    public static PageInfo convertPageInfo(Page<?> page) {
        return PageInfo.builder()
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isFirst(page.isFirst())
                .isLast(page.isLast())
                .sort(convertSort(page.getSort()))
                .build();
    }

    /**
     * buildPagingRes build
     */
    public static <T> PageRes<T> buildPagingRes(
            T content,
            int totalCount,
            int page,
            int size,
            Sort sort
    ) {
        int totalPages = (int) Math.ceil((double) totalCount / size);
        boolean isFirst = page == 0;
        boolean isLast = (page + 1) * size >= totalCount;

        PageInfo pageInfo = PageInfo.builder()
                .page(page)
                .size(size)
                .totalElements(totalCount)
                .totalPages(totalPages)
                .isFirst(isFirst)
                .isLast(isLast)
                .sort(convertSort(sort))
                .build();

        return PageRes.<T>builder()
                .content(content)
                .pageInfo(pageInfo)
                .build();
    }


    /**
     * Sort 정보
     */
    private static List<OrderBy> convertSort(Sort sort) {
        return sort.stream()
                .map(order -> OrderBy.builder()
                        .property(order.getProperty())
                        .direction(order.getDirection().name().toLowerCase())
                        .build())
                .collect(Collectors.toList());
    }
}
