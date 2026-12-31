package com.onerivet.ticketing.auth.dto;

import com.onerivet.ticketing.auth.model.Role;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private Role role;
}
