package com.lge.winx.old.feature.commoncode;

import com.lge.winx.old.domain.common.*;
import com.lge.winx.old.feature.commoncode.repository.*;
import com.lge.winx.old.feature.commoncode.dto.CommonCodeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommonCodeService {

    private final CommonCostCenterRepository commonCostCenterRepository;
    private final CommonFrequencyRepository commonFrequencyRepository;
    private final CommonLegalEntityRepository commonLegalEntityRepository;
    private final CommonMeasureCategoryRepository commonMeasureCategoryRepository;
    private final CommonOhAccountRepository commonOhAccountRepository;
    private final CommonPotentialCategoryRepository commonPotentialCategoryRepository;
    private final CommonTaskStatusRepository commonTaskStatusRepository;

    public List<CommonCodeDto> getList(String type) {
        switch (type) {
            case "cost-centers":
                return commonCostCenterRepository.findAll().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getCostCenterCode())
                                .name(e.getCostCenterName())
                                .sortOrder(e.getSortOrder())
                                .useYn(e.getUseYn())
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .build())
                        .collect(Collectors.toList());
            case "frequency":
                return commonFrequencyRepository.findAll().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getFrequencyCode())
                                .name(e.getFrequencyName())
                                .sortOrder(e.getSortOrder())
                                .useYn(e.getUseYn())
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .build())
                        .collect(Collectors.toList());
            case "legal-entities":
                return commonLegalEntityRepository.findAll().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getLegalEntityCode())
                                .name(e.getLegalEntityName())
                                .sortOrder(e.getSortOrder())
                                .useYn(e.getUseYn())
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .build())
                        .collect(Collectors.toList());
            case "measure-type":
                return commonMeasureCategoryRepository.findAll().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getCategoryCode())
                                .name(e.getCategoryName())
                                .sortOrder(e.getSortOrder())
                                .useYn(e.getUseYn())
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .build())
                        .collect(Collectors.toList());
            case "oh-accounts":
                return commonOhAccountRepository.findAll().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getOhAccountCode())
                                .name(e.getOhAccountName())
                                .sortOrder(e.getSortOrder())
                                .useYn(e.getUseYn())
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .build())
                        .collect(Collectors.toList());
            case "potential-categories":
                // 전체 항목 반환 (계층 구조 포함, useYn = true인 항목만)
                return commonPotentialCategoryRepository.findAllActiveCategories().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getCategoryCode())
                                .name(e.getCategoryName())
                                .nameEn(e.getCategoryNameEn())
                                .sortOrder(e.getSortOrder())
                                .useYn(e.getUseYn())
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .parentId(e.getParentCategory() != null ? e.getParentCategory().getId() : null)
                                .build())
                        .collect(Collectors.toList());
            case "task-status":
                return commonTaskStatusRepository.findAll().stream()
                        .map(e -> CommonCodeDto.builder()
                                .id(e.getId())
                                .type(type)
                                .code(e.getStatusCode())
                                .name(e.getStatusName())
                                .sortOrder(0) // CommonTaskStatus에는 sortOrder가 없으므로 0으로 설정
                                .useYn(true) // CommonTaskStatus에는 useYn이 없으므로 true로 설정
                                .registeredDate(e.getRegisteredDate())
                                .modifiedDate(e.getModifiedDate())
                                .build())
                        .collect(Collectors.toList());
            default:
                throw new IllegalArgumentException("Unknown common code type: " + type);
        }
    }

    @Transactional
    public CommonCodeDto save(String type, CommonCodeDto dto) {
        switch (type) {
            case "cost-centers":
                CommonCostCenter costCenter = new CommonCostCenter();
                if (dto.getId() != null) {
                    costCenter = commonCostCenterRepository.findById(dto.getId()).orElse(new CommonCostCenter());
                }
                costCenter.setCostCenterCode(dto.getCode());
                costCenter.setCostCenterName(dto.getName());
                costCenter.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
                costCenter.setUseYn(dto.getUseYn() != null ? dto.getUseYn() : true);
                CommonCostCenter savedCostCenter = commonCostCenterRepository.save(costCenter);
                dto.setId(savedCostCenter.getId());
                return dto;

            case "frequency":
                CommonFrequency frequency = new CommonFrequency();
                if (dto.getId() != null) {
                    frequency = commonFrequencyRepository.findById(dto.getId()).orElse(new CommonFrequency());
                }
                frequency.setFrequencyCode(dto.getCode());
                frequency.setFrequencyName(dto.getName());
                frequency.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
                frequency.setUseYn(dto.getUseYn() != null ? dto.getUseYn() : true);
                CommonFrequency savedFrequency = commonFrequencyRepository.save(frequency);
                dto.setId(savedFrequency.getId());
                return dto;

            case "legal-entities":
                CommonLegalEntity legalEntity = new CommonLegalEntity();
                if (dto.getId() != null) {
                    legalEntity = commonLegalEntityRepository.findById(dto.getId()).orElse(new CommonLegalEntity());
                }
                legalEntity.setLegalEntityCode(dto.getCode());
                legalEntity.setLegalEntityName(dto.getName());
                legalEntity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
                legalEntity.setUseYn(dto.getUseYn() != null ? dto.getUseYn() : true);
                CommonLegalEntity savedLegalEntity = commonLegalEntityRepository.save(legalEntity);
                dto.setId(savedLegalEntity.getId());
                return dto;

            case "measure-type":
                CommonMeasureCategory category = new CommonMeasureCategory();
                if (dto.getId() != null) {
                    category = commonMeasureCategoryRepository.findById(dto.getId())
                            .orElse(new CommonMeasureCategory());
                }
                category.setCategoryCode(dto.getCode());
                category.setCategoryName(dto.getName());
                category.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
                category.setUseYn(dto.getUseYn() != null ? dto.getUseYn() : true);
                CommonMeasureCategory savedCategory = commonMeasureCategoryRepository.save(category);
                dto.setId(savedCategory.getId());
                return dto;

            case "oh-accounts":
                CommonOhAccount account = new CommonOhAccount();
                if (dto.getId() != null) {
                    account = commonOhAccountRepository.findById(dto.getId()).orElse(new CommonOhAccount());
                }
                account.setOhAccountCode(dto.getCode());
                account.setOhAccountName(dto.getName());
                account.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
                account.setUseYn(dto.getUseYn() != null ? dto.getUseYn() : true);
                CommonOhAccount savedAccount = commonOhAccountRepository.save(account);
                dto.setId(savedAccount.getId());
                return dto;

            case "potential-categories":
                CommonPotentialCategory potCategory = new CommonPotentialCategory();
                if (dto.getId() != null) {
                    potCategory = commonPotentialCategoryRepository.findById(dto.getId())
                            .orElse(new CommonPotentialCategory());
                }
                potCategory.setCategoryCode(dto.getCode());
                potCategory.setCategoryName(dto.getName());
                potCategory.setCategoryNameEn(dto.getNameEn());
                potCategory.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
                potCategory.setUseYn(dto.getUseYn() != null ? dto.getUseYn() : true);
                // parentId 설정
                if (dto.getParentId() != null) {
                    CommonPotentialCategory parent = commonPotentialCategoryRepository.findById(dto.getParentId())
                            .orElseThrow(() -> new IllegalArgumentException("Parent category not found: " + dto.getParentId()));
                    potCategory.setParentCategory(parent);
                } else {
                    potCategory.setParentCategory(null);
                }
                CommonPotentialCategory savedPotCategory = commonPotentialCategoryRepository.save(potCategory);
                dto.setId(savedPotCategory.getId());
                // 저장된 nameEn도 반환
                dto.setNameEn(savedPotCategory.getCategoryNameEn());
                return dto;

            case "task-status":
                CommonTaskStatus taskStatus = new CommonTaskStatus();
                if (dto.getId() != null) {
                    taskStatus = commonTaskStatusRepository.findById(dto.getId())
                            .orElse(new CommonTaskStatus());
                }
                taskStatus.setStatusCode(dto.getCode());
                taskStatus.setStatusName(dto.getName());
                // description은 CommonCodeDto에 없으므로 기존 값 유지 (새로 생성하는 경우 null)
                CommonTaskStatus savedTaskStatus = commonTaskStatusRepository.save(taskStatus);
                dto.setId(savedTaskStatus.getId());
                return dto;

            default:
                throw new IllegalArgumentException("Unknown common code type: " + type);
        }
    }

    @Transactional
    public void delete(String type, Integer id) {
        switch (type) {
            case "cost-centers":
                commonCostCenterRepository.deleteById(id);
                break;
            case "frequency":
                commonFrequencyRepository.deleteById(id);
                break;
            case "legal-entities":
                commonLegalEntityRepository.deleteById(id);
                break;
            case "measure-type":
                commonMeasureCategoryRepository.deleteById(id);
                break;
            case "oh-accounts":
                commonOhAccountRepository.deleteById(id);
                break;
            case "potential-categories":
                commonPotentialCategoryRepository.deleteById(id);
                break;
            case "task-status":
                commonTaskStatusRepository.deleteById(id);
                break;
            default:
                throw new IllegalArgumentException("Unknown common code type: " + type);
        }
    }
}
