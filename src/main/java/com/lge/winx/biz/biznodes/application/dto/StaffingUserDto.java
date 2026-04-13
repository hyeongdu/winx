package com.lge.winx.biz.biznodes.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StaffingUserDto {
    private Long id;
    private String name;
    private String email;
    private CodeNameDto department;
    private CodeNameDto legalEntity;
    private CodeNameDto position;
    private CodeNameDto role;
    private Boolean eligible;

    private StaffingUserDto(Long id, String name, String email,
            CodeNameDto department, CodeNameDto legalEntity, CodeNameDto position, CodeNameDto role, Boolean eligible) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
        this.legalEntity = legalEntity;
        this.position = position;
        this.role = role;
        this.eligible = eligible;
    }

    public static StaffingUserDto of(Long id, String name, String email,
            CodeNameDto department, CodeNameDto legalEntity, CodeNameDto position, CodeNameDto role, Boolean eligible) {
        return new StaffingUserDto(id, name, email, department, legalEntity, position, role, eligible);
    }
}
