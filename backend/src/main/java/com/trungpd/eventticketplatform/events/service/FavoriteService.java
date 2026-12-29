package com.trungpd.eventticketplatform.events.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.common.mapper.PaginationMapper;
import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.events.dto.response.EventResponse;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.Favorite;
import com.trungpd.eventticketplatform.events.mapper.EventMapper;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.events.repository.FavoriteRepository;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class FavoriteService implements IFavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final EventRepository eventRepository;
    private final EventMapper eventMapper;
    private final IEventService eventService;
    private final IUserService userService;
    private final PaginationMapper paginationMapper;

    @Async("favoriteTaskExecutor")
    @Transactional
    public CompletableFuture<Void> addFavorite(Long userId, Long eventId) {
        User user = userService.findById(userId);
        validateEventExists(eventId);

        if (favoriteRepository.existsByCustomerIdAndEventId(user.getId(), eventId)) {
            throw new BusinessException("error.favorite.already-exists");
        }

        Favorite favorite = new Favorite();
        favorite.setCustomerId(user.getId());
        favorite.setEventId(eventId);
        favoriteRepository.save(favorite);
        return CompletableFuture.completedFuture(null);
    }

    @Transactional
    public void removeFavorite(Long userId, Long eventId) {
        User user = userService.findById(userId);
        Favorite favorite = favoriteRepository.findByCustomerIdAndEventId(user.getId(), eventId)
                .orElseThrow(() -> new NotFoundException("error.favorite.not-found"));
        favoriteRepository.delete(favorite);
    }

    @Transactional(readOnly = true)
    public PagedResponse<EventResponse> getFavorites(Long userId, int page, int size) {
        User user = userService.findById(userId);
        Pageable pageable = PageRequest.of(page, size, Sort.by("f.createdAt").descending());
        Page<Event> events = favoriteRepository.findFavoriteEventsByCustomerId(user.getId(), pageable);
        Page<EventResponse> responsePage = events.map(eventMapper::toResponse);
        eventService.enrichEventResponses(responsePage.getContent());
        return paginationMapper.toPagedResponse(responsePage);
    }

    private void validateEventExists(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new NotFoundException("error.event.not-found");
        }
    }

}
