package com.lge.winx.account.access.application.port;

public interface AuthorityCommandUseCase {
    void createBusinessAuthorities(String businessCode, String businessName, String regId);
    void updateBusinessAuthorities(String businessCode, String businessName, String updId);
}
