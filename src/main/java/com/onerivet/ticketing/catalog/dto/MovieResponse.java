package com.onerivet.ticketing.catalog.dto;

import lombok.Builder;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class MovieResponse {
    private Long id;
    private String title;
    private String description;
    private Integer durationMinutes;
    private String certificate;
    private List<String> genres;
    private List<String> languages;
    private LocalDate releaseDate;
    private String posterUrl;
}
