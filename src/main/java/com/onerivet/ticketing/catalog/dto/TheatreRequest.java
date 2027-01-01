package com.onerivet.ticketing.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TheatreRequest {
    @NotNull(message = "City is required")
    private Long cityId;

    @NotBlank(message = "Theatre name is required")
    private String name;

    @NotBlank(message = "Theatre address is required")
    private String address;
}
