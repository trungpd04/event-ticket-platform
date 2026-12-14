package com.trungpd.eventticketplatform.events.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.events.dto.request.AssignCheckerRequest;
import com.trungpd.eventticketplatform.events.dto.response.EventCheckerResponse;
import com.trungpd.eventticketplatform.events.dto.response.EventResponse;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.EventChecker;
import com.trungpd.eventticketplatform.events.mapper.EventMapper;
import com.trungpd.eventticketplatform.events.repository.EventCheckerRepository;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.identity.entity.Role;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.repository.UserRepository;
import com.trungpd.eventticketplatform.identity.entity.UserStatus;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventCheckerService implements IEventCheckerService {

    private final EventCheckerRepository eventCheckerRepository;
    private final EventRepository eventRepository;
    private final IUserService userService;
    private final UserRepository userRepository;
    private final EventMapper eventMapper;
    private final IEventService eventService;

    @Override
    @Transactional
    public EventCheckerResponse assignChecker(Long organizerId, Long eventId, AssignCheckerRequest request) {
        findOwnedEvent(organizerId, eventId);

        User checker = userService.findById(request.getCheckerId());
        if (checker.getRoles() == null || !checker.getRoles().contains(Role.CHECKER)) {
            throw new BusinessException("error.checker.user-not-checker");
        }
        if (!organizerId.equals(checker.getManagedByOrganizerId())) {
            throw new BusinessException("error.checker.not-owned");
        }
        if (checker.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException("error.checker.inactive");
        }

        if (eventCheckerRepository.existsByEventIdAndCheckerId(eventId, checker.getId())) {
            throw new BusinessException("error.checker.already-assigned");
        }

        EventChecker eventChecker = new EventChecker();
        eventChecker.setEventId(eventId);
        eventChecker.setCheckerId(checker.getId());

        EventChecker saved = eventCheckerRepository.save(eventChecker);
        return toResponse(saved, checker);
    }

    @Override
    @Transactional
    public void removeChecker(Long organizerId, Long eventId, Long checkerId) {
        findOwnedEvent(organizerId, eventId);
        EventChecker eventChecker = eventCheckerRepository.findByEventIdAndCheckerId(eventId, checkerId)
                .orElseThrow(() -> new BusinessException("error.checker.not-assigned"));
        eventCheckerRepository.delete(eventChecker);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventCheckerResponse> findCheckersByEvent(Long organizerId, Long eventId) {
        findOwnedEvent(organizerId, eventId);
        List<EventChecker> checkers = eventCheckerRepository.findByEventId(eventId);
        if (checkers.isEmpty()) {
            return List.of();
        }
        Map<Long, UserRepository.UserSummaryView> users = userRepository.findSummariesByIdIn(
                        checkers.stream().map(EventChecker::getCheckerId).toList())
                .stream()
                .collect(Collectors.toMap(UserRepository.UserSummaryView::getId, Function.identity()));
        return checkers.stream()
                .map(ec -> {
                    UserRepository.UserSummaryView user = users.get(ec.getCheckerId());
                    return EventCheckerResponse.builder()
                            .id(ec.getId())
                            .eventId(ec.getEventId())
                            .checkerId(ec.getCheckerId())
                            .checkerEmail(user == null ? null : user.getEmail())
                            .checkerFullName(user == null ? null : user.getFullName())
                            .createdAt(ec.getCreatedAt())
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventResponse> findAssignedEvents(Long checkerId) {
        List<Long> eventIds = eventCheckerRepository.findByCheckerId(checkerId).stream()
                .map(EventChecker::getEventId)
                .distinct()
                .toList();

        List<EventResponse> responses = eventRepository.findAllById(eventIds).stream()
                .map(eventMapper::toResponse)
                .toList();
        return eventService.enrichEventResponses(responses);
    }

    private EventCheckerResponse toResponse(EventChecker eventChecker, User checker) {
        return EventCheckerResponse.builder()
                .id(eventChecker.getId())
                .eventId(eventChecker.getEventId())
                .checkerId(eventChecker.getCheckerId())
                .checkerEmail(checker.getEmail())
                .checkerFullName(checker.getFullName())
                .createdAt(eventChecker.getCreatedAt())
                .build();
    }

    private void findOwnedEvent(Long organizerId, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));
        if (!organizerId.equals(event.getOrganizerId())) {
            throw new BusinessException("error.checker.not-event-owner");
        }
    }
}
