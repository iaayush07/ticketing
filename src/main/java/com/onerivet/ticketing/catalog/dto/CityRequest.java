package com.onerivet.ticketing.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CityRequest {
    @NotBlank(message = "City name is required")
    private String name;

    @NotBlank(message = "State is required")
    private String state;
}
