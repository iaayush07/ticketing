package com.onerivet.ticketing.catalog.controller;

import com.onerivet.ticketing.catalog.dto.ScreenRequest;
import com.onerivet.ticketing.catalog.dto.ScreenResponse;
import com.onerivet.ticketing.catalog.service.ScreenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/theatres/{theatreId}/screens")
@RequiredArgsConstructor
public class ScreenController {
    private final ScreenService screenService;

    @PostMapping
    public ResponseEntity<ScreenResponse> createScreen(@PathVariable Long id, @RequestBody @Valid ScreenRequest request, @AuthenticationPrincipal Jwt jwt){
        Long partnerId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(screenService.createScreen(id, request, partnerId));
    }
}
