package com.trungpd.eventticketplatform.events.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.common.mapper.PaginationMapper;
import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.common.storage.entity.FileEntity;
import com.trungpd.eventticketplatform.common.storage.repository.FileRepository;
import com.trungpd.eventticketplatform.common.storage.service.IFileUploadService;
import com.trungpd.eventticketplatform.events.dto.request.PublishedEventUpdateRequest;
import com.trungpd.eventticketplatform.events.dto.request.RejectEventUpdateRequest;
import com.trungpd.eventticketplatform.events.dto.response.EventUpdateRequestResponse;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.Category;
import com.trungpd.eventticketplatform.events.entity.EventStatus;
import com.trungpd.eventticketplatform.events.entity.EventUpdateRequest;
import com.trungpd.eventticketplatform.events.entity.EventUpdateRequestStatus;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.events.repository.EventUpdateRequestRepository;
import com.trungpd.eventticketplatform.events.repository.CategoryRepository;
import com.trungpd.eventticketplatform.events.service.ICategoryService;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.repository.UserRepository;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventUpdateRequestService implements IEventUpdateRequestService {

    private final EventUpdateRequestRepository eventUpdateRequestRepository;
    private final EventRepository eventRepository;
    private final IUserService userService;
    private final IEventService eventService;
    private final PaginationMapper paginationMapper;
    private final ICategoryService categoryService;
    private final IFileUploadService fileUploadService;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final FileRepository fileRepository;

    @Override
    @Transactional
    public EventUpdateRequestResponse createEventUpdateRequest(Long userId, Long eventId, PublishedEventUpdateRequest request) {
        User user = userService.findById(userId);
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        if (!event.getOrganizerId().equals(user.getId())) {
            throw new BusinessException("error.event.not-owner");
        }

        if (event.getStatus() != EventStatus.PUBLISHED && event.getStatus() != EventStatus.ONGOING) {
            throw new BusinessException("error.event-update-request.invalid-status");
        }

        EventUpdateRequest updateRequest = new EventUpdateRequest();
        updateRequest.setEventId(eventId);
        updateRequest.setOrganizerId(user.getId());
        updateRequest.setStatus(EventUpdateRequestStatus.PENDING_REVIEW);
        updateRequest.setPayload(request);

        EventUpdateRequest saved = eventUpdateRequestRepository.save(updateRequest);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<EventUpdateRequestResponse> getEventUpdateRequests(EventUpdateRequestStatus status, Pageable pageable) {
        Page<EventUpdateRequest> page;
        if (status == null) {
            page = eventUpdateRequestRepository.findAll(pageable);
        } else {
            page = eventUpdateRequestRepository.findByStatus(status, pageable);
        }
        Map<Long, EventUpdateRequestResponse> responses = toResponses(page.getContent()).stream()
                .collect(Collectors.toMap(EventUpdateRequestResponse::getId, Function.identity()));
        return paginationMapper.toPagedResponse(page.map(request -> responses.get(request.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public EventUpdateRequestResponse getEventUpdateRequestDetail(Long id) {
        EventUpdateRequest request = eventUpdateRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.event-update-request.not-found"));
        return toResponse(request);
    }

    @Override
    @Transactional
    public EventUpdateRequestResponse approveEventUpdateRequest(Long adminUserId, Long id) {
        EventUpdateRequest request = eventUpdateRequestRepository.findByIdAndStatus(id, EventUpdateRequestStatus.PENDING_REVIEW)
                .orElseThrow(() -> new NotFoundException("error.event-update-request.not-found"));

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        if (event.getStatus() != EventStatus.PUBLISHED && event.getStatus() != EventStatus.ONGOING) {
            throw new BusinessException("error.event-update-request.invalid-event-status");
        }

        eventService.applyPublishedEventUpdate(adminUserId, event, request.getPayload());

        request.setStatus(EventUpdateRequestStatus.APPROVED);
        request.setReviewedBy(adminUserId);
        request.setReviewedAt(LocalDateTime.now());
        EventUpdateRequest saved = eventUpdateRequestRepository.save(request);

        return toResponse(saved);
    }

    @Override
    @Transactional
    public EventUpdateRequestResponse rejectEventUpdateRequest(Long adminUserId, Long id, RejectEventUpdateRequest request) {
        EventUpdateRequest updateRequest = eventUpdateRequestRepository.findByIdAndStatus(id, EventUpdateRequestStatus.PENDING_REVIEW)
                .orElseThrow(() -> new NotFoundException("error.event-update-request.not-found"));

        updateRequest.setStatus(EventUpdateRequestStatus.REJECTED);
        updateRequest.setReviewedBy(adminUserId);
        updateRequest.setReviewedAt(LocalDateTime.now());
        updateRequest.setRejectionReason(request.getRejectionReason());
        EventUpdateRequest saved = eventUpdateRequestRepository.save(updateRequest);

        return toResponse(saved);
    }

    private List<EventUpdateRequestResponse> toResponses(List<EventUpdateRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }
        Map<Long, Event> events = eventRepository.findAllById(
                        requests.stream().map(EventUpdateRequest::getEventId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Event::getId, Function.identity()));
        Map<Long, UserRepository.UserSummaryView> organizers = userRepository.findSummariesByIdIn(
                        requests.stream().map(EventUpdateRequest::getOrganizerId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(UserRepository.UserSummaryView::getId, Function.identity()));
        Map<Long, Category> categories = categoryRepository.findAllById(requests.stream()
                        .map(EventUpdateRequest::getPayload)
                        .filter(Objects::nonNull)
                        .map(PublishedEventUpdateRequest::getCategoryId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList())
                .stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
        Map<Long, FileEntity> files = fileRepository.findAllById(requests.stream()
                        .map(EventUpdateRequest::getPayload)
                        .filter(Objects::nonNull)
                        .flatMap(payload -> java.util.stream.Stream.of(
                                payload.getThumbnailFileId(), payload.getBannerFileId()))
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList())
                .stream()
                .collect(Collectors.toMap(FileEntity::getId, Function.identity()));

        return requests.stream().map(request -> {
            PublishedEventUpdateRequest payload = request.getPayload();
            Event event = events.get(request.getEventId());
            UserRepository.UserSummaryView organizer = organizers.get(request.getOrganizerId());
            Category category = payload == null ? null : categories.get(payload.getCategoryId());
            FileEntity thumbnail = payload == null ? null : files.get(payload.getThumbnailFileId());
            FileEntity banner = payload == null ? null : files.get(payload.getBannerFileId());
            return buildResponse(
                    request,
                    event == null ? null : event.getTitle(),
                    organizer == null ? null : organizer.getEmail(),
                    category == null ? null : category.getName(),
                    thumbnail == null ? null : thumbnail.getUrl(),
                    banner == null ? null : banner.getUrl());
        }).toList();
    }

    private EventUpdateRequestResponse toResponse(EventUpdateRequest request) {
        Event event = null;
        User organizer = null;
        try {
            event = eventRepository.findById(request.getEventId()).orElse(null);
        } catch (Exception e) {
            log.warn("Could not load event for update request {}", request.getId());
        }
        try {
            organizer = userService.findById(request.getOrganizerId());
        } catch (Exception e) {
            log.warn("Could not load organizer for update request {}", request.getId());
        }

        PublishedEventUpdateRequest payload = request.getPayload();
        String categoryName = null;
        if (payload != null && payload.getCategoryId() != null) {
            try {
                categoryName = categoryService.findById(payload.getCategoryId()).getName();
            } catch (Exception e) {
                log.warn("Could not load category {} for update request {}", payload.getCategoryId(), request.getId());
            }
        }
        String thumbnailUrl = resolveFileUrl(payload != null ? payload.getThumbnailFileId() : null);
        String bannerUrl = resolveFileUrl(payload != null ? payload.getBannerFileId() : null);

        return buildResponse(
                request,
                event != null ? event.getTitle() : null,
                organizer != null ? organizer.getEmail() : null,
                categoryName,
                thumbnailUrl,
                bannerUrl);
    }

    private EventUpdateRequestResponse buildResponse(EventUpdateRequest request, String eventTitle,
                                                       String organizerEmail, String categoryName,
                                                       String thumbnailUrl, String bannerUrl) {
        return EventUpdateRequestResponse.builder()
                .id(request.getId())
                .eventId(request.getEventId())
                .eventTitle(eventTitle)
                .organizerId(request.getOrganizerId())
                .organizerEmail(organizerEmail)
                .categoryName(categoryName)
                .thumbnailUrl(thumbnailUrl)
                .bannerUrl(bannerUrl)
                .payload(request.getPayload())
                .status(request.getStatus())
                .rejectionReason(request.getRejectionReason())
                .reviewedBy(request.getReviewedBy())
                .reviewedAt(request.getReviewedAt())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .build();
    }

    private String resolveFileUrl(Long fileId) {
        if (fileId == null) {
            return null;
        }
        try {
            return fileUploadService.getFileUrl(fileId);
        } catch (Exception e) {
            log.warn("Could not resolve file url for {}", fileId);
            return null;
        }
    }

}
