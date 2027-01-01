package com.onerivet.ticketing.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ScreenRequest {
    @NotBlank(message = "Screen name is required")
    private String name;

    @Valid
    @NotEmpty(message = "Add at least one row")
    private List<SeatRowRequest> rows;
}
