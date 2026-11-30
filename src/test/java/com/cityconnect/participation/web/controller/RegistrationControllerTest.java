package com.cityconnect.participation.web.controller;


import com.cityconnect.participation.exception.AlreadyRegisteredException;
import com.cityconnect.participation.registration.model.RegistrationStatus;
import com.cityconnect.participation.registration.service.RegistrationService;
import com.cityconnect.participation.web.dto.ActivityRegistrationsResponse;
import com.cityconnect.participation.web.dto.RegistrationRequest;
import com.cityconnect.participation.web.dto.RegistrationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(RegistrationController.class)
public class RegistrationControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistrationService registrationService;

    private final UUID userId = UUID.randomUUID();
    private final UUID activityId = UUID.randomUUID();
    private final UUID registrationId = UUID.randomUUID();

    @Test
    void register_returnsCreatedWithTheRegistration() throws Exception {
        when(registrationService.register(any(RegistrationRequest.class)))
                .thenReturn(new RegistrationResponse(registrationId, userId, activityId,
                        RegistrationStatus.CONFIRMED, LocalDateTime.now()));
        mockMvc.perform(post("/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.userId").value(userId.toString()));
    }
    @Test
    void register_returnsConflictWhenUserIsAlreadyRegistered() throws Exception{
        when(registrationService.register(any(RegistrationRequest.class)))
                .thenThrow(new AlreadyRegisteredException("The user is already registered for this activity."));

        mockMvc.perform(post("/registrations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody(2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }
    @Test void cancel_returnsNoContent() throws Exception{
        mockMvc.perform(delete("/registrations/{id}",registrationId))
                .andExpect(status().isNoContent());

        verify(registrationService).cancel(registrationId);
    }
    @Test
    void getSummary_returnsConfirmedAndWaitlistedCounts() throws Exception{
        when(registrationService.getSummary(activityId))
                .thenReturn(new ActivityRegistrationsResponse(activityId,3L,1L));
        mockMvc.perform(get("/activities/{activityId}/registrations", activityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(3))
                .andExpect(jsonPath("$.waitlisted").value(1));
    }


    private String requestBody(int capacity){
        return String.format("{\"userId\":\"%s\",\"activityId\":\"%s\",\"capacity\":%d}",
                userId, activityId, capacity);
    }





}
