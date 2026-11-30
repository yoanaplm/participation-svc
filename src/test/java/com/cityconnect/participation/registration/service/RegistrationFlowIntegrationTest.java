package com.cityconnect.participation.registration.service;

import com.cityconnect.participation.exception.AlreadyRegisteredException;
import com.cityconnect.participation.registration.model.RegistrationStatus;
import com.cityconnect.participation.web.dto.ActivityRegistrationsResponse;
import com.cityconnect.participation.web.dto.RegistrationRequest;
import com.cityconnect.participation.web.dto.RegistrationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
public class RegistrationFlowIntegrationTest {
    @Autowired
    private RegistrationService registrationService;

    @Test
    void flow_confirmsUntilFullThenWaitlistsAndPromotedOnCancel() {
        UUID activityId = UUID.randomUUID();
        RegistrationResponse first = registrationService.register(buildRequest(UUID.randomUUID(), activityId, 1));
        RegistrationResponse second = registrationService.register(buildRequest(UUID.randomUUID(), activityId, 1));
        assertEquals(RegistrationStatus.CONFIRMED, first.getStatus());
        assertEquals(RegistrationStatus.WAITLISTED, second.getStatus());

        registrationService.cancel(first.getId());

        ActivityRegistrationsResponse summary = registrationService.getSummary((activityId));
        assertEquals(1L, summary.getConfirmed());
        assertEquals(0L, summary.getWaitlisted());
    }

    @Test
    void register_rejectsTheSameUserTwice(){
        UUID userId = UUID.randomUUID();
        UUID activityId = UUID.randomUUID();
        registrationService.register(buildRequest(userId,activityId,5));

        assertThrows(AlreadyRegisteredException.class,() ->registrationService.register(buildRequest(userId,activityId,5)));

    }
    private RegistrationRequest buildRequest(UUID userId, UUID activityId, int capacity) {
        RegistrationRequest request = new RegistrationRequest();
        request.setUserId(userId);
        request.setActivityId(activityId);
        request.setCapacity(capacity);
        return request;
    }

}
