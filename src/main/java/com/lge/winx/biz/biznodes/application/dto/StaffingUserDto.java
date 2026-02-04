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
    private CodeNameDto position;
    private CodeNameDto role;

    public StaffingUserDto(Long id, String name, String email,
            CodeNameDto department, CodeNameDto position, CodeNameDto role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
        this.position = position;
        this.role = role;
    }

    public static StaffingUserDto of(Long id, String name, String email,
            CodeNameDto department, CodeNameDto position, CodeNameDto role) {
        return new StaffingUserDto(id, name, email, department, position, role);
    }
}
