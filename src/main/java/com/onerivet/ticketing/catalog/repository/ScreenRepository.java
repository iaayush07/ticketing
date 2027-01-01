package com.onerivet.ticketing.catalog.repository;

import com.onerivet.ticketing.catalog.model.Screen;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScreenRepository extends JpaRepository<Screen, Long> {
    boolean existsByTheatreIdAndName(Long theatreId, String name);
}
