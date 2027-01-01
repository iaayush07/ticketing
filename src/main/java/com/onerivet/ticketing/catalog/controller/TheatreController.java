package com.onerivet.ticketing.catalog.controller;

import com.onerivet.ticketing.catalog.dto.TheatreRequest;
import com.onerivet.ticketing.catalog.dto.TheatreResponse;
import com.onerivet.ticketing.catalog.dto.TheatreStatusRequest;
import com.onerivet.ticketing.catalog.service.TheatreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/theatres")
@RequiredArgsConstructor
public class TheatreController {
    public final TheatreService theatreService;

    @GetMapping()
    public ResponseEntity<List<TheatreResponse>> getApprovedTheatres(@RequestParam Long cityId){
        return ResponseEntity.ok(theatreService.getApprovedTheatres(cityId));
    }

    @PostMapping
    public ResponseEntity<TheatreResponse> createTheatre(@Valid @RequestBody TheatreRequest request, @AuthenticationPrincipal Jwt jwt){
        Long partnerId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(theatreService.createTheatre(request, partnerId));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TheatreResponse> changeStatus(@PathVariable Long id,@Valid @RequestBody TheatreStatusRequest request){
        return ResponseEntity.ok(theatreService.changeStatus(id, request.getStatus()));
    }
}
