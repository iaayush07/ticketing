package com.onerivet.ticketing.catalog.service;

import com.onerivet.ticketing.auth.repository.UserRepository;
import com.onerivet.ticketing.catalog.dto.TheatreRequest;
import com.onerivet.ticketing.catalog.dto.TheatreResponse;
import com.onerivet.ticketing.catalog.model.City;
import com.onerivet.ticketing.catalog.model.Theatre;
import com.onerivet.ticketing.catalog.model.TheatreStatus;
import com.onerivet.ticketing.catalog.repository.CityRepository;
import com.onerivet.ticketing.catalog.repository.TheatreRepository;
import com.onerivet.ticketing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TheatreService {
    private final TheatreRepository theatreRepository;
    private final CityRepository cityRepository;
    private final UserRepository userRepository;

    @Transactional
    public TheatreResponse createTheatre(TheatreRequest request, Long partnerId){
        City city = cityRepository.findById(request.getCityId()).orElseThrow(() -> new ResourceNotFoundException("City not found"));

        Theatre theatre = Theatre.builder()
                .name(request.getName())
                .address(request.getAddress())
                .status(TheatreStatus.PENDING)
                .partner(userRepository.getReferenceById(partnerId))
                .city(city)
                .build();
        return toResponse(theatreRepository.save(theatre));
    }

    public List<TheatreResponse> getApprovedTheatres(Long cityId){
        return theatreRepository.findByCityIdAndStatus(cityId,TheatreStatus.APPROVED, Sort.by("name")).stream().map(this::toResponse).toList();
    }

    @Transactional
    public TheatreResponse changeStatus(Long id, TheatreStatus status){
        Theatre theatre = theatreRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Theatre not found"));
        theatre.changeStatus(status);
        return toResponse(theatre);
    }

    private TheatreResponse toResponse(Theatre theatre){
        return TheatreResponse.builder()
                .address(theatre.getAddress())
                .id(theatre.getId())
                .cityId(theatre.getCity().getId())
                .cityName(theatre.getCity().getName())
                .name(theatre.getName())
                .status(theatre.getStatus())
                .build();
    }
}
