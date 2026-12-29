package com.onerivet.ticketing.catalog.repository;

import com.onerivet.ticketing.catalog.model.City;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CityRepository extends JpaRepository<City, Long> {
}
