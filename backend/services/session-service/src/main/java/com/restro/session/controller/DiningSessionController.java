package com.restro.session.controller;

import com.restro.session.dto.request.StartSessionRequest;
import com.restro.session.dto.request.UpdateSessionStatusRequest;
import com.restro.session.dto.response.DiningSessionResponse;
import com.restro.session.entities.DiningSession;
import com.restro.session.mapper.DiningSessionMapper;
import com.restro.session.service.DiningSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class DiningSessionController {
    private final DiningSessionService diningSessionService;
    private final DiningSessionMapper diningSessionMapper;

    @PostMapping("/start")
    public ResponseEntity<DiningSessionResponse> startSession(@Valid @RequestBody StartSessionRequest request) {
        DiningSession session = diningSessionService.startOrGetSession(request.tableId());
        return ResponseEntity.ok(diningSessionMapper.toResponse(session));
    }

    @PatchMapping("/{sessionId}/status")
    public ResponseEntity<DiningSessionResponse> updateSessionStatus(@PathVariable UUID sessionId,
            @Valid @RequestBody UpdateSessionStatusRequest request) {
        DiningSession updatedSession = diningSessionService.updateSessionStatus(sessionId, request.status());
        return ResponseEntity.ok(diningSessionMapper.toResponse(updatedSession));
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<DiningSessionResponse> getSessionById(@PathVariable UUID sessionId) {
        DiningSession session = diningSessionService.getSessionById(sessionId);
        return ResponseEntity.ok(diningSessionMapper.toResponse(session));
    }

    @PatchMapping("/{sessionId}/activity")
    public ResponseEntity<DiningSessionResponse> updateSessionActivity(@PathVariable UUID sessionId) {
        DiningSession session = diningSessionService.updateSessionActivity(sessionId);
        return ResponseEntity.ok(diningSessionMapper.toResponse(session));
    }
}