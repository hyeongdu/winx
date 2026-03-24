package com.lge.winx.account.auth.application;

import com.lge.sso.crypt.CaCrypt;
import com.lge.winx.account.auth.application.dto.LoginResult;
import com.lge.winx.account.auth.application.port.SsoLoginUseCase;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.TimeZone;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SsoLoginService implements SsoLoginUseCase {

    @Value("${sso.redirect-url:/}")
    private String ssoRedirectUrl;

    @Override
    public LoginResult login(String strOfcId, String strOfcData) {

        // Agentless URL
        String ofcRedirectUrl = "http://sso.lge.com/agentless/seoul/winxAgentless.jsp";

        String ssoId = "";
        String ssoEmp = "";
        String ssoHeaderId = "";

        log.info("strOfcId: {}", strOfcId);
        log.info("strOfcData: {}", strOfcData);

        // 기본 AES 256 설정
        CaCrypt.setKey(CaCrypt.AES_256_MODE);

        String errorMessage = null;

        if (false) {
            ssoHeaderId = ssoId;
        } else {
            try {
                String[] extTimeValue = CaCrypt.decrypt(strOfcData).split("\\|");
                String[] extValue = CaCrypt.decrypt(strOfcData).split(";");
                String[] extValueId = CaCrypt.decrypt(strOfcId).split("\\|");
                strOfcId = CaCrypt.decrypt(strOfcId);

                log.info("extTimeValue: {}", Arrays.toString(extTimeValue));
                log.info("extValue: {}", Arrays.toString(extValue));
                log.info("extValueId: {}", Arrays.toString(extValueId));

                String ofcdataTime = extTimeValue[0];
                String ofcidTime = extValueId[0];

                SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyyMMddHHmmss");
                DATE_FORMAT.setTimeZone(TimeZone.getTimeZone("GMT"));
                long TIME_OUT = 5 * 60 * 1000;
                Date now = new Date(System.currentTimeMillis() - TIME_OUT);

                Date ofcdataTimeStamp = null;
                Date ofcidTimeStamp = null;
                try {
                    ofcdataTimeStamp = DATE_FORMAT.parse(ofcdataTime);
                    ofcidTimeStamp = DATE_FORMAT.parse(ofcidTime);
                } catch (Exception e) {
                    e.printStackTrace();
                    errorMessage = "SSO time parse error";
                }

                log.info("ofcdataTimeStamp : {}", ofcdataTimeStamp);
                log.info("ofcidTimeStamp : {}", ofcidTimeStamp);

                if (errorMessage == null
                        && (ofcdataTimeStamp.compareTo(now) < 0 || ofcidTimeStamp.compareTo(now) < 0)) {
                    System.out.println("시간이 유효하지 않습니다.");
                    errorMessage = "시간이 유효하지 않습니다.";
                } else if (errorMessage == null) {
                    for (int i = 0; i < extValue.length; i++) {
                        int subIndex = extValue[i].indexOf("=");
                        if (extValue[i].substring(0, subIndex).equals("uid")) {
                            ssoId = extValue[i].substring(subIndex + 1);
                        }
                        if (extValue[i].substring(0, subIndex).equals("employeenumber")) {
                            ssoEmp = extValue[i].substring(subIndex + 1);
                        }
                    }
                    ssoHeaderId = extValueId[1];
                }

                if (extValue == null || extValueId == null) {
                    log.info("SSO에서 사용자 정보가 없습니다.");
                    errorMessage = "SSO user info not found";
                }

            } catch (Exception e) {
                log.error("ERROR", e);
                errorMessage = "SSO parsing error";
            }
        }

        if (errorMessage == null && ssoHeaderId.equals(ssoId)) {
            log.info("ssoId: {}", ssoId);
            log.info("ssoEmp: {}", ssoEmp);
            return new LoginResult("test", "test", ssoRedirectUrl);
        } else {
            log.info("사용자가 동일하지 않습니다.");
            if (errorMessage == null) {
                errorMessage = "사용자가 동일하지 않습니다.";
            }
            throw new RuntimeException(errorMessage);
        }
    }
}
