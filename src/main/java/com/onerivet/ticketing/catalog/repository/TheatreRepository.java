package com.onerivet.ticketing.catalog.repository;

import com.onerivet.ticketing.catalog.model.Theatre;
import com.onerivet.ticketing.catalog.model.TheatreStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TheatreRepository extends JpaRepository<Theatre, Long> {
    @EntityGraph(attributePaths = "city")
    List<Theatre> findByCityIdAndStatus(Long cityId, TheatreStatus status, Sort sort);

    @EntityGraph(attributePaths = "city")
    List<Theatre> findByPartnerId(Long partnerId, Sort sort);
}
