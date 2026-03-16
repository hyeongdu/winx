package com.lge.winx.biz.biznodes.support;

public final class BusinessImageUrls {

    private BusinessImageUrls() {
    }

    public static String of(Long businessId) {
        return "/api/be/v2/businesses/" + businessId + "/image";
    }
}
