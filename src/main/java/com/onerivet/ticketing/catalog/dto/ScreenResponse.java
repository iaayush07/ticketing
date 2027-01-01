package com.onerivet.ticketing.catalog.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ScreenResponse {
    private Long id;
    private Long theatreId;
    private int totalSeats;
    private String name;
}
