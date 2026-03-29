package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import org.springframework.stereotype.Component;

/**
 * measure_potential_history 및 detail_history 매핑:
 * 업데이트 시점의 데이터를 history에 기록하고, is_changed_* 로 변경 여부를 구분.
 */
@Component
public class MeasurePotentialHistoryMapper {

    public MeasurePotentialHistory toHistoryEntity(MeasurePotentialHistoryCreateCommand command) {
        MeasurePotentialHistory history = new MeasurePotentialHistory();
        history.setMeasurePotentialId(command.getMeasurePotentialId());
        history.setNodeMeasureId(command.getNodeMeasureId());
        history.setMeasureAccountCode(command.getMeasureAccountCode());
        history.setMeasureAccountName(command.getMeasureAccountName());
        history.setCurrencyCode(command.getCurrencyCode());
        history.setVersion(command.getVersion());
        history.setIsChanged(command.isChanged());
        history.setIsChangedMeasureAccountCode(command.isChangedMeasureAccountCode());
        history.setIsChangedMeasureAccountName(command.isChangedMeasureAccountName());
        history.setRegId(command.getRegId());
        history.setRegDtm(command.getRegDtm());
        return history;
    }

    public MeasurePotentialDetailHistory toDetailHistoryEntity(
            Long historyId,
            MeasurePotentialHistoryCreateCommand.DetailCommand detailCommand,
            String regId,
            java.time.LocalDateTime regDtm) {

        MeasurePotentialDetailHistory dh = new MeasurePotentialDetailHistory();
        dh.setMeasurePotentialDetailId(detailCommand.getMeasurePotentialDetailId());
        dh.setMeasurePotentialHistoryId(historyId);
        dh.setYear(detailCommand.getYear());

        dh.setAmountJan(detailCommand.getAmountJan());
        dh.setAmountFeb(detailCommand.getAmountFeb());
        dh.setAmountMar(detailCommand.getAmountMar());
        dh.setAmountApr(detailCommand.getAmountApr());
        dh.setAmountMay(detailCommand.getAmountMay());
        dh.setAmountJun(detailCommand.getAmountJun());
        dh.setAmountJul(detailCommand.getAmountJul());
        dh.setAmountAug(detailCommand.getAmountAug());
        dh.setAmountSep(detailCommand.getAmountSep());
        dh.setAmountOct(detailCommand.getAmountOct());
        dh.setAmountNov(detailCommand.getAmountNov());
        dh.setAmountDec(detailCommand.getAmountDec());
        dh.setTotalAmount(detailCommand.getTotalAmount());

        dh.setIsChangedJan(detailCommand.isChangedJan());
        dh.setIsChangedFeb(detailCommand.isChangedFeb());
        dh.setIsChangedMar(detailCommand.isChangedMar());
        dh.setIsChangedApr(detailCommand.isChangedApr());
        dh.setIsChangedMay(detailCommand.isChangedMay());
        dh.setIsChangedJun(detailCommand.isChangedJun());
        dh.setIsChangedJul(detailCommand.isChangedJul());
        dh.setIsChangedAug(detailCommand.isChangedAug());
        dh.setIsChangedSep(detailCommand.isChangedSep());
        dh.setIsChangedOct(detailCommand.isChangedOct());
        dh.setIsChangedNov(detailCommand.isChangedNov());
        dh.setIsChangedDec(detailCommand.isChangedDec());
        dh.setIsChangedTotalAmount(detailCommand.isChangedTotalAmount());

        dh.setRegId(regId);
        dh.setRegDtm(regDtm);
        return dh;
    }
}
