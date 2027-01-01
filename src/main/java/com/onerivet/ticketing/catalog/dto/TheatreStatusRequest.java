package com.onerivet.ticketing.catalog.dto;

import com.onerivet.ticketing.catalog.model.TheatreStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TheatreStatusRequest {

    @NotNull(message = "Status is required")
    private TheatreStatus status;
}
