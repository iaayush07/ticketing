package com.onerivet.ticketing.catalog.dto;

import com.onerivet.ticketing.catalog.model.SeatCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeatRowRequest {
    @NotBlank(message = "Row label is required")
    private String rowLabel;

    @NotNull(message = "Seat count is required")
    @Min(value = 1, message = "A row needs at least 1 seat")
    @Max(value = 50, message = "A row can have at most 50 seats")
    private Integer seatCount;

    @NotNull(message = "Seat count is required")
    private SeatCategory category;
}
