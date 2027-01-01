package com.onerivet.ticketing.catalog.dto;

import com.onerivet.ticketing.catalog.model.TheatreStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class TheatreResponse {
    private Long id;
    private String name;
    private String address;
    private Long cityId;
    private String cityName;
    private TheatreStatus status;
}
