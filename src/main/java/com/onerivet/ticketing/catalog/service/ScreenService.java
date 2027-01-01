package com.onerivet.ticketing.catalog.service;

import com.onerivet.ticketing.catalog.dto.ScreenRequest;
import com.onerivet.ticketing.catalog.dto.ScreenResponse;
import com.onerivet.ticketing.catalog.dto.SeatRowRequest;
import com.onerivet.ticketing.catalog.model.Screen;
import com.onerivet.ticketing.catalog.model.Seat;
import com.onerivet.ticketing.catalog.model.Theatre;
import com.onerivet.ticketing.catalog.repository.ScreenRepository;
import com.onerivet.ticketing.catalog.repository.SeatRepository;
import com.onerivet.ticketing.catalog.repository.TheatreRepository;
import com.onerivet.ticketing.exception.DuplicateResourceException;
import com.onerivet.ticketing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ScreenService {
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;
    private final TheatreRepository theatreRepository;

    @Transactional
    public ScreenResponse createScreen(Long theatreId, ScreenRequest request, Long partnerId){
        Theatre theatre = theatreRepository.findById(theatreId)
                .filter(t -> t.getPartner().getId().equals(partnerId))
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found"));

        if (screenRepository.existsByTheatreIdAndName(theatreId, request.getName())) {
            throw new DuplicateResourceException("Screen already exists");
        }

        Screen screen = screenRepository.save(Screen.builder()
                .theatre(theatre)
                .name(request.getName())
                .build());

        List<Seat> seats = new ArrayList<>();
        Set<String> usedRows = new HashSet<>();
        for (SeatRowRequest row : request.getRows()) {
            String rowLabel = row.getRowLabel().trim().toUpperCase();
            if (!usedRows.add(rowLabel)) {
                throw new DuplicateResourceException("Row " + rowLabel + " is repeated");
            }

            for (int number = 1; number <= row.getSeatCount(); number++) {
                seats.add(Seat.builder()
                        .screen(screen)
                        .rowLabel(rowLabel)
                        .seatNumber(number)
                        .category(row.getCategory())
                        .build());
            }
        }

        seatRepository.saveAll(seats);
        return toResponse(screen, seats.size());
    }

    private ScreenResponse toResponse(Screen screen, int totalSeats){
        return ScreenResponse.builder()
                .id(screen.getId())
                .name(screen.getName())
                .theatreId(screen.getTheatre().getId())
                .totalSeats(totalSeats)
                .build();
    }
}
