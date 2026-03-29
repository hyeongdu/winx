package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MeasurePotentialHistoryCreateCommand {
    private final Long measurePotentialId;
    private final Long nodeMeasureId;
    private final String measureAccountCode;
    private final String measureAccountName;
    private final String currencyCode;
    private final int version;
    private final boolean isChanged;
    private final boolean isChangedMeasureAccountCode;
    private final boolean isChangedMeasureAccountName;
    private final String regId;
    private final LocalDateTime regDtm;

    private final DetailCommand detail;

    @Getter
    @Builder
    public static class DetailCommand {
        private final Long measurePotentialDetailId;
        private final Integer year;

        private final BigDecimal amountJan;
        private final BigDecimal amountFeb;
        private final BigDecimal amountMar;
        private final BigDecimal amountApr;
        private final BigDecimal amountMay;
        private final BigDecimal amountJun;
        private final BigDecimal amountJul;
        private final BigDecimal amountAug;
        private final BigDecimal amountSep;
        private final BigDecimal amountOct;
        private final BigDecimal amountNov;
        private final BigDecimal amountDec;
        private final BigDecimal totalAmount;

        private final boolean isChangedJan;
        private final boolean isChangedFeb;
        private final boolean isChangedMar;
        private final boolean isChangedApr;
        private final boolean isChangedMay;
        private final boolean isChangedJun;
        private final boolean isChangedJul;
        private final boolean isChangedAug;
        private final boolean isChangedSep;
        private final boolean isChangedOct;
        private final boolean isChangedNov;
        private final boolean isChangedDec;
        private final boolean isChangedTotalAmount;
    }

    public static MeasurePotentialHistoryCreateCommand of(
            MeasurePotential originalPotential,
            MeasurePotentialDetail originalDetail,
            SavePotentialExecutionItemRequest itemReq,
            int version,
            String regId,
            LocalDateTime regDtm,
            String currencyCode) {

        DetailCommand detailCommand = null;
        if (originalDetail != null || itemReq != null) {
            BigDecimal origJan = originalDetail != null ? originalDetail.getAmountJan() : null;
            BigDecimal origFeb = originalDetail != null ? originalDetail.getAmountFeb() : null;
            BigDecimal origMar = originalDetail != null ? originalDetail.getAmountMar() : null;
            BigDecimal origApr = originalDetail != null ? originalDetail.getAmountApr() : null;
            BigDecimal origMay = originalDetail != null ? originalDetail.getAmountMay() : null;
            BigDecimal origJun = originalDetail != null ? originalDetail.getAmountJun() : null;
            BigDecimal origJul = originalDetail != null ? originalDetail.getAmountJul() : null;
            BigDecimal origAug = originalDetail != null ? originalDetail.getAmountAug() : null;
            BigDecimal origSep = originalDetail != null ? originalDetail.getAmountSep() : null;
            BigDecimal origOct = originalDetail != null ? originalDetail.getAmountOct() : null;
            BigDecimal origNov = originalDetail != null ? originalDetail.getAmountNov() : null;
            BigDecimal origDec = originalDetail != null ? originalDetail.getAmountDec() : null;
            BigDecimal origTotal = originalDetail != null ? originalDetail.getTotalAmount() : null;

            Long detailId = originalDetail != null ? originalDetail.getId() : itemReq.getDetailId();
            Integer year = originalDetail != null ? originalDetail.getYear() : itemReq.getYear();

            detailCommand = DetailCommand.builder()
                    .measurePotentialDetailId(detailId)
                    .year(year)
                    .amountJan(itemReq.getAmountJan())
                    .amountFeb(itemReq.getAmountFeb())
                    .amountMar(itemReq.getAmountMar())
                    .amountApr(itemReq.getAmountApr())
                    .amountMay(itemReq.getAmountMay())
                    .amountJun(itemReq.getAmountJun())
                    .amountJul(itemReq.getAmountJul())
                    .amountAug(itemReq.getAmountAug())
                    .amountSep(itemReq.getAmountSep())
                    .amountOct(itemReq.getAmountOct())
                    .amountNov(itemReq.getAmountNov())
                    .amountDec(itemReq.getAmountDec())
                    .totalAmount(itemReq.getTotalAmount())
                    .isChangedJan(isChanged(origJan, itemReq.getAmountJan()))
                    .isChangedFeb(isChanged(origFeb, itemReq.getAmountFeb()))
                    .isChangedMar(isChanged(origMar, itemReq.getAmountMar()))
                    .isChangedApr(isChanged(origApr, itemReq.getAmountApr()))
                    .isChangedMay(isChanged(origMay, itemReq.getAmountMay()))
                    .isChangedJun(isChanged(origJun, itemReq.getAmountJun()))
                    .isChangedJul(isChanged(origJul, itemReq.getAmountJul()))
                    .isChangedAug(isChanged(origAug, itemReq.getAmountAug()))
                    .isChangedSep(isChanged(origSep, itemReq.getAmountSep()))
                    .isChangedOct(isChanged(origOct, itemReq.getAmountOct()))
                    .isChangedNov(isChanged(origNov, itemReq.getAmountNov()))
                    .isChangedDec(isChanged(origDec, itemReq.getAmountDec()))
                    .isChangedTotalAmount(isChanged(origTotal, itemReq.getTotalAmount()))
                    .build();
        }

        boolean yearChanged = originalDetail != null && itemReq != null
                && !Objects.equals(originalDetail.getYear(), itemReq.getYear());
        boolean detailDataChanged = yearChanged || detailCommandHasAnyAmountChanged(detailCommand);

        return MeasurePotentialHistoryCreateCommand.builder()
                .measurePotentialId(originalPotential.getId())
                .nodeMeasureId(originalPotential.getNodeMeasureId())
                .measureAccountCode(originalPotential.getMeasureAccountCode())
                .measureAccountName(originalPotential.getMeasureAccountName())
                .currencyCode(currencyCode)
                .version(version)
                .isChanged(detailDataChanged)
                .isChangedMeasureAccountCode(false)
                .isChangedMeasureAccountName(false)
                .regId(regId)
                .regDtm(regDtm)
                .detail(detailCommand)
                .build();
    }

    /**
     * MeasurePotentialDetail 기반 오버로드.
     * 통화 변경·신규 추가 등 SavePotentialExecutionItemRequest 없이 Detail 엔티티만으로 History Command 생성.
     *
     * @param isPotentialNew potential 행 자체가 신규인 경우 true. 헤더 is_changed_* 플래그를 실제 값 유무로 계산.
     */
    public static MeasurePotentialHistoryCreateCommand of(
            MeasurePotential originalPotential,
            MeasurePotentialDetail originalDetail,
            MeasurePotentialDetail newDetail,
            int version,
            String regId,
            LocalDateTime regDtm,
            boolean isPotentialNew,
            String currencyCode) {

        DetailCommand detailCommand = null;
        if (originalDetail != null || newDetail != null) {
            BigDecimal origJan = originalDetail != null ? originalDetail.getAmountJan() : null;
            BigDecimal origFeb = originalDetail != null ? originalDetail.getAmountFeb() : null;
            BigDecimal origMar = originalDetail != null ? originalDetail.getAmountMar() : null;
            BigDecimal origApr = originalDetail != null ? originalDetail.getAmountApr() : null;
            BigDecimal origMay = originalDetail != null ? originalDetail.getAmountMay() : null;
            BigDecimal origJun = originalDetail != null ? originalDetail.getAmountJun() : null;
            BigDecimal origJul = originalDetail != null ? originalDetail.getAmountJul() : null;
            BigDecimal origAug = originalDetail != null ? originalDetail.getAmountAug() : null;
            BigDecimal origSep = originalDetail != null ? originalDetail.getAmountSep() : null;
            BigDecimal origOct = originalDetail != null ? originalDetail.getAmountOct() : null;
            BigDecimal origNov = originalDetail != null ? originalDetail.getAmountNov() : null;
            BigDecimal origDec = originalDetail != null ? originalDetail.getAmountDec() : null;
            BigDecimal origTotal = originalDetail != null ? originalDetail.getTotalAmount() : null;

            Long detailId = originalDetail != null ? originalDetail.getId() : newDetail.getId();
            Integer year = originalDetail != null ? originalDetail.getYear() : newDetail.getYear();

            detailCommand = DetailCommand.builder()
                    .measurePotentialDetailId(detailId)
                    .year(year)
                    .amountJan(newDetail.getAmountJan())
                    .amountFeb(newDetail.getAmountFeb())
                    .amountMar(newDetail.getAmountMar())
                    .amountApr(newDetail.getAmountApr())
                    .amountMay(newDetail.getAmountMay())
                    .amountJun(newDetail.getAmountJun())
                    .amountJul(newDetail.getAmountJul())
                    .amountAug(newDetail.getAmountAug())
                    .amountSep(newDetail.getAmountSep())
                    .amountOct(newDetail.getAmountOct())
                    .amountNov(newDetail.getAmountNov())
                    .amountDec(newDetail.getAmountDec())
                    .totalAmount(newDetail.getTotalAmount())
                    .isChangedJan(isChanged(origJan, newDetail.getAmountJan()))
                    .isChangedFeb(isChanged(origFeb, newDetail.getAmountFeb()))
                    .isChangedMar(isChanged(origMar, newDetail.getAmountMar()))
                    .isChangedApr(isChanged(origApr, newDetail.getAmountApr()))
                    .isChangedMay(isChanged(origMay, newDetail.getAmountMay()))
                    .isChangedJun(isChanged(origJun, newDetail.getAmountJun()))
                    .isChangedJul(isChanged(origJul, newDetail.getAmountJul()))
                    .isChangedAug(isChanged(origAug, newDetail.getAmountAug()))
                    .isChangedSep(isChanged(origSep, newDetail.getAmountSep()))
                    .isChangedOct(isChanged(origOct, newDetail.getAmountOct()))
                    .isChangedNov(isChanged(origNov, newDetail.getAmountNov()))
                    .isChangedDec(isChanged(origDec, newDetail.getAmountDec()))
                    .isChangedTotalAmount(isChanged(origTotal, newDetail.getTotalAmount()))
                    .build();
        }

        boolean changedAccountCode = isPotentialNew && originalPotential.getMeasureAccountCode() != null;
        boolean changedAccountName = isPotentialNew && originalPotential.getMeasureAccountName() != null;
        boolean yearChanged = originalDetail != null && newDetail != null
                && !Objects.equals(originalDetail.getYear(), newDetail.getYear());
        boolean detailDataChanged = yearChanged || detailCommandHasAnyAmountChanged(detailCommand);

        return MeasurePotentialHistoryCreateCommand.builder()
                .measurePotentialId(originalPotential.getId())
                .nodeMeasureId(originalPotential.getNodeMeasureId())
                .measureAccountCode(originalPotential.getMeasureAccountCode())
                .measureAccountName(originalPotential.getMeasureAccountName())
                .currencyCode(currencyCode)
                .version(version)
                .isChanged(changedAccountCode || changedAccountName || detailDataChanged)
                .isChangedMeasureAccountCode(changedAccountCode)
                .isChangedMeasureAccountName(changedAccountName)
                .regId(regId)
                .regDtm(regDtm)
                .detail(detailCommand)
                .build();
    }

    /**
     * 동일 potential·동일 버전에서 연도(detail)마다 생성한 command들의 <b>헤더</b>만 OR 병합한다.
     * detail은 비우며, 각 command의 {@link #getDetail()} 은 호출부에서 별도로 저장한다.
     */
    public static MeasurePotentialHistoryCreateCommand mergeHeaderOnly(List<MeasurePotentialHistoryCreateCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            throw new IllegalArgumentException("commands must not be empty");
        }
        MeasurePotentialHistoryCreateCommand first = commands.get(0);
        boolean mergedChanged = false;
        boolean mergedCode = false;
        boolean mergedName = false;
        for (MeasurePotentialHistoryCreateCommand c : commands) {
            mergedChanged |= c.isChanged();
            mergedCode |= c.isChangedMeasureAccountCode();
            mergedName |= c.isChangedMeasureAccountName();
        }
        return MeasurePotentialHistoryCreateCommand.builder()
                .measurePotentialId(first.getMeasurePotentialId())
                .nodeMeasureId(first.getNodeMeasureId())
                .measureAccountCode(first.getMeasureAccountCode())
                .measureAccountName(first.getMeasureAccountName())
                .currencyCode(first.getCurrencyCode())
                .version(first.getVersion())
                .isChanged(mergedChanged)
                .isChangedMeasureAccountCode(mergedCode)
                .isChangedMeasureAccountName(mergedName)
                .regId(first.getRegId())
                .regDtm(first.getRegDtm())
                .detail(null)
                .build();
    }

    private static boolean isChanged(BigDecimal orig, BigDecimal req) {
        if (orig == null && req == null)
            return false;
        if (orig == null || req == null)
            return true;
        return orig.compareTo(req) != 0;
    }

    private static boolean detailCommandHasAnyAmountChanged(DetailCommand dc) {
        if (dc == null) {
            return false;
        }
        return dc.isChangedJan()
                || dc.isChangedFeb()
                || dc.isChangedMar()
                || dc.isChangedApr()
                || dc.isChangedMay()
                || dc.isChangedJun()
                || dc.isChangedJul()
                || dc.isChangedAug()
                || dc.isChangedSep()
                || dc.isChangedOct()
                || dc.isChangedNov()
                || dc.isChangedDec()
                || dc.isChangedTotalAmount();
    }
}
