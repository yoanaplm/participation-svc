package com.cityconnect.participation.registration.service;

import com.cityconnect.participation.exception.AlreadyRegisteredException;
import com.cityconnect.participation.exception.RegistrationNotFoundException;
import com.cityconnect.participation.registration.model.Registration;
import com.cityconnect.participation.registration.model.RegistrationStatus;
import com.cityconnect.participation.registration.repository.RegistrationRepository;
import com.cityconnect.participation.web.dto.ActivityRegistrationsResponse;
import com.cityconnect.participation.web.dto.RegistrationRequest;
import com.cityconnect.participation.web.dto.RegistrationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RegistrationServiceTest {

    @Mock
    private RegistrationRepository registrationRepository;

    @InjectMocks
    private RegistrationService registrationService;

    private final UUID userId = UUID.randomUUID();
    private final UUID activityId = UUID.randomUUID();


    @Test
    void register_confirmsUserWhenSpotsAreFree() {
        when(registrationRepository.existsByUserAndActivity(userId, activityId)).thenReturn(false);
        when(registrationRepository.countByActivityAndStatus(activityId, RegistrationStatus.CONFIRMED)).thenReturn(1L);
        when(registrationRepository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationResponse response = registrationService.register(buildRequest(2));

        assertEquals(RegistrationStatus.CONFIRMED, response.getStatus());
        assertEquals(userId, response.getUserId());
        assertEquals(activityId, response.getActivityId());

    }

    @Test
    void register_putsUserOnWaitingListWhenActivityIsFull() {
        when(registrationRepository.existsByUserAndActivity(userId, activityId)).thenReturn(false);
        when(registrationRepository.countByActivityAndStatus(activityId, RegistrationStatus.CONFIRMED)).thenReturn(2L);
        when(registrationRepository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationResponse response = registrationService.register(buildRequest(2));
        assertEquals(RegistrationStatus.WAITLISTED, response.getStatus());
    }

    @Test
    void register_throwsWhenUserIsAlreadyRegistered() {
        when(registrationRepository.existsByUserAndActivity(userId, activityId)).thenReturn(true);

        assertThrows(AlreadyRegisteredException.class, () -> registrationService.register(buildRequest(2)));

        verify(registrationRepository, never()).save(any(Registration.class));

    }

    @Test
    void cancel_promotesFirstWaitlistedWhenConfirmedRegistrationIsCancelled() {
        UUID registrationId = UUID.randomUUID();
        Registration confirmed = buildRegistration(RegistrationStatus.CONFIRMED);
        Registration waitlisted = buildRegistration(RegistrationStatus.WAITLISTED);
        when(registrationRepository.findById(registrationId)).thenReturn(Optional.of(confirmed));
        when(registrationRepository.findByActivityAndStatusOrdered(activityId, RegistrationStatus.WAITLISTED)).thenReturn(List.of(waitlisted));
        registrationService.cancel(registrationId);
        verify(registrationRepository).delete(confirmed);
        verify(registrationRepository).save(waitlisted);
        assertEquals(RegistrationStatus.CONFIRMED, waitlisted.getStatus());
    }

    @Test
    void cancel_doesNotPromoteAnyoneWhenNobodyIsWaiting() {
        UUID registrationId = UUID.randomUUID();
        Registration confirmed = buildRegistration(RegistrationStatus.CONFIRMED);
        when(registrationRepository.findById(registrationId)).thenReturn(Optional.of(confirmed));
        when(registrationRepository.findByActivityAndStatusOrdered(activityId, RegistrationStatus.WAITLISTED)).thenReturn(List.of());

        registrationService.cancel(registrationId);

        verify(registrationRepository).delete(confirmed);
        verify(registrationRepository, never()).save(any(Registration.class));

    }

    @Test
    void cancel_doesNotPromoteAnyoneWhenWaitlistedRegistrationIsCancelled() {
        UUID registrationId = UUID.randomUUID();
        Registration waitlisted = buildRegistration(RegistrationStatus.WAITLISTED);
        when(registrationRepository.findById(registrationId)).thenReturn(Optional.of(waitlisted));

        registrationService.cancel(registrationId);

        verify(registrationRepository).delete(waitlisted);
        verify(registrationRepository, never())
                .findByActivityAndStatusOrdered(any(UUID.class), any(RegistrationStatus.class));
    }

    @Test
    void cancel_throwsWhenRegistrationDoesNotExist() {
        UUID registrationId = UUID.randomUUID();
        when(registrationRepository.findById(registrationId)).thenReturn(Optional.empty());
        assertThrows(RegistrationNotFoundException.class, () -> registrationService.cancel(registrationId));
        verify(registrationRepository, never()).delete(any(Registration.class));
    }

    @Test
    void getSummary_returnsConfirmedAndWaitlistedCount() {
        when(registrationRepository.countByActivityAndStatus(activityId, RegistrationStatus.CONFIRMED)).thenReturn(3L);
        when(registrationRepository.countByActivityAndStatus(activityId, RegistrationStatus.WAITLISTED)).thenReturn(2L);
        ActivityRegistrationsResponse summary = registrationService.getSummary(activityId);

        assertEquals(activityId, summary.getActivityId());
        assertEquals(3L, summary.getConfirmed());
        assertEquals(2L, summary.getWaitlisted());
    }

    @Test
    void getForUser_returnsAllRegistrationsOfTheUser() {
        Registration registration = buildRegistration(RegistrationStatus.CONFIRMED);
        when(registrationRepository.findAllByUser(userId)).thenReturn(List.of(registration));
        List<RegistrationResponse> responses = registrationService.getForUser(userId);

        assertEquals(1, responses.size());
        assertEquals(activityId, responses.get(0).getActivityId());
        assertEquals(RegistrationStatus.CONFIRMED, responses.get(0).getStatus());

    }

    private RegistrationRequest buildRequest(int capacity){
        RegistrationRequest request=new RegistrationRequest();
        request.setUserId(userId);
        request.setActivityId(activityId);
        request.setCapacity(capacity);
        return request;
    }
    private Registration buildRegistration(RegistrationStatus status){
        Registration registration = new Registration();
        registration.setUserId(userId);
        registration.setActivityId(activityId);
        registration.setStatus(status);
        return registration;
    }


}
