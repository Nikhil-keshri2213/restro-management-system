
package com.restro.session.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.restro.session.dto.request.StartSessionRequest;
import com.restro.session.dto.response.DiningSessionResponse;
import com.restro.session.entities.DiningSession;
import com.restro.session.enums.SessionStatus;
import com.restro.session.exception.InvalidSessionStatusException;
import com.restro.session.exception.SessionNotFoundException;
import com.restro.session.mapper.DiningSessionMapper;
import com.restro.session.service.DiningSessionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DiningSessionController.class)
class DiningSessionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DiningSessionService diningSessionService;

    @MockitoBean
    private DiningSessionMapper diningSessionMapper;

    private final UUID sessionId =
            UUID.fromString("610f2d8d-5b0b-40b9-81e7-676bb0b8b43b");

    private final UUID tableId =
            UUID.fromString("09e415ec-3f32-4812-b542-a1c0050387f9");

    private DiningSession createSession(SessionStatus status) {

        DiningSession session = new DiningSession();

        session.setId(sessionId);
        session.setTableId(tableId);
        session.setCustomerName("Rahul");
        session.setCustomerEmail("rahul@example.com");
        session.setNumberOfPeople(3);
        session.setStatus(status);

        session.setStartedAt(Instant.parse("2026-12-14T10:00:00Z"));
        session.setLastActivityAt(Instant.parse("2026-12-14T10:00:00Z"));
        session.setOrderPlaced(false);

        if (status != SessionStatus.ACTIVE) {
            session.setClosedAt(
                    Instant.parse("2026-12-14T10:30:00Z"));
        }

        return session;
    }

    private DiningSessionResponse createResponse(SessionStatus status) {

        return new DiningSessionResponse(
                sessionId,
                tableId,
                "Rahul",
                "rahul@example.com",
                3,
                status,
                Instant.parse("2026-12-14T10:00:00Z"),
                Instant.parse("2026-12-14T10:00:00Z"),
                false,
                status == SessionStatus.ACTIVE
                        ? null
                        : Instant.parse("2026-12-14T10:30:00Z")
        );
    }

    @Test
    void startSession_shouldReturn200AndCustomerDetails() throws Exception {

        StartSessionRequest request = new StartSessionRequest(
                tableId,
                "Rahul",
                "rahul@example.com",
                3
        );

        DiningSession session = createSession(SessionStatus.ACTIVE);
        DiningSessionResponse response =
                createResponse(SessionStatus.ACTIVE);

        when(diningSessionService.startOrGetSession(any(StartSessionRequest.class)))
                .thenReturn(session);

        when(diningSessionMapper.toResponse(session))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/sessions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.tableId").value(tableId.toString()))
                .andExpect(jsonPath("$.customerName").value("Rahul"))
                .andExpect(jsonPath("$.customerEmail").value("rahul@example.com"))
                .andExpect(jsonPath("$.numberOfPeople").value(3))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(diningSessionService).startOrGetSession(any(StartSessionRequest.class));
    }

    @Test
    void startSession_shouldReturn400_whenTableIdIsMissing() throws Exception {

        String requestBody = """
                {
                    "tableId": null,
                    "customerName": "Rahul",
                    "customerEmail": "rahul@example.com",
                    "numberOfPeople": 3
                }
                """;

        mockMvc.perform(post("/api/v1/sessions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }

    @Test
    void startSession_shouldReturn400_whenCustomerNameIsMissing() throws Exception {

        String requestBody = """
                {
                    "tableId": "%s",
                    "customerName": "",
                    "customerEmail": "rahul@example.com",
                    "numberOfPeople": 3
                }
                """.formatted(tableId);

        mockMvc.perform(post("/api/v1/sessions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }

    @Test
    void startSession_shouldReturn400_whenEmailIsInvalid() throws Exception {

        String requestBody = """
                {
                    "tableId": "%s",
                    "customerName": "Rahul",
                    "customerEmail": "invalid-email",
                    "numberOfPeople": 3
                }
                """.formatted(tableId);

        mockMvc.perform(post("/api/v1/sessions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }

    @Test
    void startSession_shouldReturn400_whenNumberOfPeopleIsMissing() throws Exception {

        String requestBody = """
                {
                    "tableId": "%s",
                    "customerName": "Rahul",
                    "customerEmail": "rahul@example.com",
                    "numberOfPeople": null
                }
                """.formatted(tableId);

        mockMvc.perform(post("/api/v1/sessions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }

    @Test
    void startSession_shouldReturn400_whenNumberOfPeopleIsZero() throws Exception {

        String requestBody = """
                {
                    "tableId": "%s",
                    "customerName": "Rahul",
                    "customerEmail": "rahul@example.com",
                    "numberOfPeople": 0
                }
                """.formatted(tableId);

        mockMvc.perform(post("/api/v1/sessions/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }

    @Test
    void getSessionById_shouldReturn200_whenSessionExists() throws Exception {

        DiningSession session = createSession(SessionStatus.ACTIVE);
        DiningSessionResponse response =
                createResponse(SessionStatus.ACTIVE);

        when(diningSessionService.getSessionById(sessionId))
                .thenReturn(session);

        when(diningSessionMapper.toResponse(session))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/sessions/{sessionId}", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.customerName").value("Rahul"))
                .andExpect(jsonPath("$.customerEmail").value("rahul@example.com"))
                .andExpect(jsonPath("$.numberOfPeople").value(3))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(diningSessionService).getSessionById(sessionId);
    }

    @Test
    void getSessionById_shouldReturn404_whenSessionDoesNotExist() throws Exception {

        when(diningSessionService.getSessionById(sessionId))
                .thenThrow(new SessionNotFoundException(sessionId));

        mockMvc.perform(get("/api/v1/sessions/{sessionId}", sessionId))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateSessionStatus_shouldReturn200_whenSessionIsCompleted() throws Exception {

        DiningSession session = createSession(SessionStatus.COMPLETED);
        DiningSessionResponse response =
                createResponse(SessionStatus.COMPLETED);

        when(diningSessionService.updateSessionStatus(
                sessionId, SessionStatus.COMPLETED))
                .thenReturn(session);

        when(diningSessionMapper.toResponse(session))
                .thenReturn(response);

        String requestBody = """
                {
                    "status": "COMPLETED"
                }
                """;

        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/status", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.closedAt").isNotEmpty());

        verify(diningSessionService).updateSessionStatus(
                sessionId, SessionStatus.COMPLETED);
    }

    @Test
    void updateSessionStatus_shouldReturn400_whenStatusIsMissing() throws Exception {

        String requestBody = """
                {
                    "status": null
                }
                """;

        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/status", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }

    @Test
    void updateSessionStatus_shouldReturn400_whenTransitionIsInvalid() throws Exception {

        when(diningSessionService.updateSessionStatus(
                sessionId, SessionStatus.ACTIVE))
                .thenThrow(new InvalidSessionStatusException(
                        "Session is already active"));

        String requestBody = """
                {
                    "status": "ACTIVE"
                }
                """;

        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/status", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getSessionById_shouldReturn400_whenSessionIdIsInvalid() throws Exception {

        mockMvc.perform(get("/api/v1/sessions/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(diningSessionService);
    }
}
