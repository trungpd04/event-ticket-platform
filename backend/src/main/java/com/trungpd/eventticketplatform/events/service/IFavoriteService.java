package com.trungpd.eventticketplatform.events.service;

import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.events.dto.response.EventResponse;

import java.util.concurrent.CompletableFuture;

public interface IFavoriteService {

    CompletableFuture<Void> addFavorite(Long userId, Long eventId);

    void removeFavorite(Long userId, Long eventId);

    PagedResponse<EventResponse> getFavorites(Long userId, int page, int size);
}
