package com.onerivet.ticketing.catalog.service;

import com.onerivet.ticketing.catalog.dto.CityRequest;
import com.onerivet.ticketing.catalog.dto.CityResponse;
import com.onerivet.ticketing.catalog.model.City;
import com.onerivet.ticketing.catalog.repository.CityRepository;
import com.onerivet.ticketing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CityService {
    private final CityRepository cityRepository;

    public List<CityResponse> getCities(){
        List<CityResponse> responses = new ArrayList<>();
        return cityRepository.findAll(Sort.by("name")).stream().map(this::toResponse).toList();
    }

    public CityResponse createCity(CityRequest request){
        City city = City.builder()
                .name(request.getName())
                .state(request.getState())
                .build();
        return toResponse(cityRepository.save(city));
    }

    public CityResponse getCityById(Long id){
        City city = cityRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("City not found"));
        return toResponse(city);
    }

    @Transactional
    public CityResponse updateCity(Long id, CityRequest request){
        City city = cityRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("City not found"));
        city.update(request.getName(), request.getState());
        return toResponse(city);
    }

    public CityResponse deleteCity(Long id){
        City city = cityRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("City not found"));
        cityRepository.delete(city);
        return toResponse(city);
    }

    private CityResponse toResponse(City city){
        return CityResponse.builder().id(city.getId()).name(city.getName()).state(city.getState()).build();
    }
}
