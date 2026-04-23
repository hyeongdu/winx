package com.lge.winx.account.auth.application;

import com.lge.sso.crypt.CaCrypt;
import com.lge.winx.account.auth.application.dto.LoginResult;
import com.lge.winx.account.auth.application.port.SsoLoginUseCase;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.enums.GuestUser;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SsoLoginService implements SsoLoginUseCase {

    @Value("${app.index-url:/}")
    private String ssoRedirectUrl;

    private final UserQueryPort userQueryPort;
    private final JwtProvider jwtProvider;

    @Override
    public LoginResult login(String strOfcId, String strOfcData) {

        SsoDecryptResult decrypted = decrypt(strOfcId, strOfcData);

        if (decrypted.errorMessage() == null && decrypted.ssoHeaderId().equals(decrypted.ssoId())) {
            log.info("ssoId: {}", decrypted.ssoId());
            log.info("ssoEmp: {}", decrypted.ssoEmp());

            String sessionId = UUID.randomUUID().toString();
            String subject = userQueryPort.findByUserCode(decrypted.ssoId())
                    .map(user -> String.valueOf(user.getId()))
                    .orElse(GuestUser.GUEST.getSubject());
            Map<String, Object> extraClaims = Map.of("ssoId", decrypted.ssoId());
            String accessToken = jwtProvider.generateToken(subject, sessionId, extraClaims);
            String refreshToken = jwtProvider.generateRefreshToken(subject, sessionId, extraClaims);

            return new LoginResult(accessToken, refreshToken, ssoRedirectUrl);
        } else {
            log.info("사용자가 동일하지 않습니다.");
            String errorMessage = decrypted.errorMessage() != null ? decrypted.errorMessage() : "사용자가 동일하지 않습니다.";
            throw new RuntimeException(errorMessage);
        }
    }

    private SsoDecryptResult decrypt(String strOfcId, String strOfcData) {
        // 기본 AES 256 설정
        CaCrypt.setKey(CaCrypt.AES_256_MODE);

        String ssoId = "";
        String ssoEmp = "";
        String ssoHeaderId = "";
        String errorMessage = null;

        try {
            String[] extTimeValue = CaCrypt.decrypt(strOfcData).split("\\|");
            String[] extValue = CaCrypt.decrypt(strOfcData).split(";");
            String[] extValueId = CaCrypt.decrypt(strOfcId).split("\\|");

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

        } catch (Exception e) {
            log.error("ERROR", e);
            errorMessage = "SSO parsing error";
        }

        return new SsoDecryptResult(ssoId, ssoEmp, ssoHeaderId, errorMessage);
    }

    private record SsoDecryptResult(String ssoId, String ssoEmp, String ssoHeaderId, String errorMessage) {}
}
