<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@page import="java.util.Date"%>
<%@page import="java.text.SimpleDateFormat"%>
<%@page import="com.lge.sso.crypt.CaCrypt"%>

<%

//Agent less URL
//  URL 은 SSO 담당자가 정의 한 URL 로 설정
String ofcRedirectUrl = “http://sso.lge.com/agentless/seoul/winxAgentless.jsp";

//ofcid와 ofcdata는 SSO가 전달하는 암호화 값
String strOfcId = request.getParameter(＂ofcid＂);
String strOfcData = request.getParameter(＂ofcdata＂);
String ssoId = "";
String ssoEmp = "";
String ssoHeaderId = "";



//기본 AES 256 으로 설정 하고 AES256 지원이 안될경우 JCE 확장 하고서 테스트 필요
// SSO에서는 기본 AES256 설정임 자세한 문의는 SSO 담당자에게 문의
CaCrypt.setKey(CaCrypt.AES_256_MODE);

System.out.println("start : " + start);

String[] extTimeValue = CaCrypt.decrypt(strOfcData).split("\\|");
String[] extValue = CaCrypt.decrypt(strOfcData).split(";");
String[] extValueId = CaCrypt.decrypt(strOfcId).split("\\|");
strOfcId = CaCrypt.decrypt(strOfcId);
if(extValue == null || extValueId == null){
    System.out.println("SSO에서 전달된 사용자 정보가 없습니다.");
    // 정보 대조하여 잘못된 정보로 접속시 에러 메세지 호출
}else{

    String ofcdataTime = extTimeValue[0];
    String ofcidTime = extValueId[0];

    SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyyMMddHHmmss");
    DATE_FORMAT.setTimeZone(TimeZone.getTimeZone("GMT"));  //GMT시간으로 변환
    long TIME_OUT = 5 * 60 * 1000;
    //SSO가 전달한 데이터를 5분허용

    Date now = new Date(System.currentTimeMillis() - TIME_OUT);

    Date ofcdataTimeStamp = null;
    Date ofcidTimeStamp = null;
    try {
        ofcdataTimeStamp = DATE_FORMAT.parse(ofcdataTime);
        ofcidTimeStamp = DATE_FORMAT.parse(ofcidTime);
    } catch (Exception e) {
        // TODO: handle exception
        e.printStackTrace();
    }

    System.out.println(ofcdataTimeStamp);
    System.out.println(ofcidTimeStamp);
    //ofcdataTimeStamp, ofcidTimeStamp 의 경우는 GMT 기준 시간입니다.
    //보안상 시간이 같아야 하기에 시간체크 진행합니다.

    if(ofcdataTimeStamp.compareTo(now) < 0 || ofcidTimeStamp.compareTo(now) < 0 ) {
        System.out.println(＂시간이 동일하지 않습니다.＂);
    }else{
        for(int I = 0; I < extValue.length; i++) {
            int subIndex = extValue[i].indexOf("=");
            //ID와 사번중 필요한 값을 사용하시면 됩니다.
            if (extValue[i].substring(0, subIndex).equals("uid"))
                ssoId = extValue[i].substring(subIndex + 1); 	//사용자 ID

            if (extValue[i].substring(0, subIndex).equals("employeenumber"))
                ssoEmp = extValue[i].substring(subIndex + 1);	//사용자 사번
        }
    ssoHeaderId = extValueId[1];
}

}
<%
    if(ssoHeaderId.equals(ssoId)){
        //동일한 사용자입니다.
        // 시스템 세션 생성
        System.out.println(ssoId);
        System.out.println(ssoEmp);
    }else{
        // 사용자가 동일하지 않습니다.
        System.out.println("사용자가 동일하지 않습니다.");
    }
}
%>
