package com.onerivet.ticketing.catalog.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name="movies")
@Builder
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Movie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String description;
    private Integer durationMinutes;
    private String certificate;
    private List<String> genres;
    private List<String> languages;
    private LocalDate releaseDate;
    private String posterUrl;
    @Builder.Default
    private boolean active = true;
    @CreationTimestamp
    private Instant createdAt;
}
