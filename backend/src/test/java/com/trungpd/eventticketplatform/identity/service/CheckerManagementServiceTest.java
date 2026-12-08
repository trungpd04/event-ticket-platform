package com.trungpd.eventticketplatform.identity.service;

import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.identity.dto.request.CreateCheckerRequest;
import com.trungpd.eventticketplatform.identity.dto.request.UpdateCheckerStatusRequest;
import com.trungpd.eventticketplatform.identity.dto.response.UserResponse;
import com.trungpd.eventticketplatform.identity.entity.Role;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.entity.UserStatus;
import com.trungpd.eventticketplatform.identity.mapper.UserMapper;
import com.trungpd.eventticketplatform.identity.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckerManagementServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private CheckerManagementService service;

    @Test
    void findAllCheckers_shouldQueryOnlyOrganizerPool() {
        when(userRepository.findAllByRoleAndManagedByOrganizerId(Role.CHECKER, 7L)).thenReturn(List.of());

        assertTrue(service.findAllCheckers(7L).isEmpty());
        verify(userRepository).findAllByRoleAndManagedByOrganizerId(Role.CHECKER, 7L);
    }

    @Test
    void createChecker_shouldSetOrganizerOwnership() {
        CreateCheckerRequest request = new CreateCheckerRequest();
        request.setEmail("checker@example.com");
        request.setPassword("password123");
        request.setFullName("Checker A");
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(UserResponse.builder().build());

        service.createChecker(7L, request);

        verify(userRepository).save(argThat(user ->
                user.getManagedByOrganizerId().equals(7L)
                        && user.getRoles().contains(Role.CHECKER)
                        && user.getStatus() == UserStatus.ACTIVE));
    }

    @Test
    void updateStatus_shouldNotFindCheckerOwnedByAnotherOrganizer() {
        UpdateCheckerStatusRequest request = new UpdateCheckerStatusRequest();
        request.setStatus(UserStatus.BANNED);
        when(userRepository.findByIdAndManagedByOrganizerId(10L, 7L)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> service.updateStatus(7L, 10L, request));

        assertEquals("error.checker.not-found", exception.getMessageKey());
        verify(userRepository, never()).save(any());
    }
}
