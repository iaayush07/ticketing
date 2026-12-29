package com.onerivet.ticketing.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class MovieRequest {
    @NotBlank(message = "Movie title is required.")
    private String title;
    @NotBlank(message = "Movie description is required.")
    private String description;
    @NotNull(message = "Duration is required.")
    @Positive(message = "Duration must be more than 0.")
    private Integer durationMinutes;
    @NotBlank(message = "Movie certificate is required.")
    private String certificate;
    @NotEmpty(message = "Add at least one genre.")
    private List<String> genres;
    @NotEmpty(message = "Add at least one Movie languages")
    private List<String> languages;
    private LocalDate releaseDate;
    private String posterUrl;
}
