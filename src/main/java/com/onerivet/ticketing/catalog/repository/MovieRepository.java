package com.onerivet.ticketing.catalog.repository;

import com.onerivet.ticketing.catalog.model.Movie;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    List<Movie> findByActiveTrue(Sort sort);
    Optional<Movie> findByIdAndActiveTrue(Long Id);
}
