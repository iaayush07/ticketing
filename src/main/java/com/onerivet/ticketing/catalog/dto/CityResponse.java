package com.onerivet.ticketing.catalog.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CityResponse {
    private Long id;
    private String name;
    private String state;
}
