package com.onerivet.ticketing.catalog.service;

import com.onerivet.ticketing.catalog.dto.MovieRequest;
import com.onerivet.ticketing.catalog.dto.MovieResponse;
import com.onerivet.ticketing.catalog.model.Movie;
import com.onerivet.ticketing.catalog.repository.MovieRepository;
import com.onerivet.ticketing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;

    public List<MovieResponse> getMovies() {
        return movieRepository.findByActiveTrue(Sort.by("title"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public MovieResponse getMovieById(Long id) {
        return toResponse(findMovie(id));
    }

    public MovieResponse createMovie(MovieRequest request) {
        Movie movie = Movie.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .durationMinutes(request.getDurationMinutes())
                .certificate(request.getCertificate())
                .genres(request.getGenres())
                .languages(request.getLanguages())
                .releaseDate(request.getReleaseDate())
                .posterUrl(request.getPosterUrl())
                .build();
        return toResponse(movieRepository.save(movie));
    }

    @Transactional
    public MovieResponse updateMovie(Long id, MovieRequest request) {
        Movie movie = findMovie(id);
        movie.setTitle(request.getTitle());
        movie.setDescription(request.getDescription());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setCertificate(request.getCertificate());
        movie.setGenres(request.getGenres());
        movie.setLanguages(request.getLanguages());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setPosterUrl(request.getPosterUrl());
        return toResponse(movie);
    }

    @Transactional
    public void deleteMovie(Long id) {
        findMovie(id).setActive(false);
    }

    private Movie findMovie(Long id) {
        return movieRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
    }

    private MovieResponse toResponse(Movie movie) {
        return MovieResponse.builder()
                .id(movie.getId())
                .title(movie.getTitle())
                .description(movie.getDescription())
                .durationMinutes(movie.getDurationMinutes())
                .certificate(movie.getCertificate())
                .genres(movie.getGenres())
                .languages(movie.getLanguages())
                .releaseDate(movie.getReleaseDate())
                .posterUrl(movie.getPosterUrl())
                .build();
    }
}