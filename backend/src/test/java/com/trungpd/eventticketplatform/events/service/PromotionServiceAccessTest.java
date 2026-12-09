package com.trungpd.eventticketplatform.events.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.mapper.PromotionMapper;
import com.trungpd.eventticketplatform.events.repository.PromotionRepository;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromotionServiceAccessTest {

    @Mock private PromotionRepository promotionRepository;
    @Mock private IEventService eventService;
    @Mock private PromotionMapper promotionMapper;
    @Mock private IUserService userService;
    @InjectMocks private PromotionService promotionService;

    @Test
    void getPromotionsByEvent_notOwner_shouldThrow() {
        User organizer = new User();
        organizer.setId(1L);
        Event event = new Event();
        event.setId(10L);
        event.setOrganizerId(2L);
        when(userService.findById(1L)).thenReturn(organizer);
        when(eventService.findEventById(10L)).thenReturn(event);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> promotionService.getPromotionsByEvent(1L, 10L));

        assertEquals("error.event.not-owner", exception.getMessageKey());
        verify(promotionRepository, never()).findByEventId(10L);
    }
}
