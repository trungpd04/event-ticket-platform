package com.trungpd.eventticketplatform.events.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.common.mapper.PaginationMapper;
import com.trungpd.eventticketplatform.common.storage.entity.FileEntity;
import com.trungpd.eventticketplatform.common.storage.enums.FileType;
import com.trungpd.eventticketplatform.common.storage.repository.FileRepository;
import com.trungpd.eventticketplatform.common.storage.service.IFileUploadService;
import com.trungpd.eventticketplatform.common.response.PagedResponse;
import com.trungpd.eventticketplatform.events.dto.request.CreateEventRequest;
import com.trungpd.eventticketplatform.events.dto.request.PublishedEventUpdateRequest;
import com.trungpd.eventticketplatform.events.dto.request.UpdateEventFeePolicyRequest;
import com.trungpd.eventticketplatform.events.dto.request.UpdateEventRequest;
import com.trungpd.eventticketplatform.events.dto.request.UpdateEventStatusRequest;
import com.trungpd.eventticketplatform.events.dto.response.*;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.Category;
import com.trungpd.eventticketplatform.events.entity.EventPayoutInfo;
import com.trungpd.eventticketplatform.events.entity.EventSetting;
import com.trungpd.eventticketplatform.events.entity.EventStatus;
import com.trungpd.eventticketplatform.events.entity.FeePolicy;
import com.trungpd.eventticketplatform.events.entity.Promotion;
import com.trungpd.eventticketplatform.events.entity.Province;
import com.trungpd.eventticketplatform.events.entity.Ward;
import com.trungpd.eventticketplatform.events.enums.TimeFilter;
import com.trungpd.eventticketplatform.events.mapper.CategoryMapper;
import com.trungpd.eventticketplatform.events.mapper.EventMapper;
import com.trungpd.eventticketplatform.events.mapper.EventPayoutInfoMapper;
import com.trungpd.eventticketplatform.events.mapper.EventSettingMapper;
import com.trungpd.eventticketplatform.events.mapper.LocationMapper;
import com.trungpd.eventticketplatform.events.mapper.PromotionMapper;
import com.trungpd.eventticketplatform.events.repository.EventPayoutInfoRepository;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.events.repository.EventSettingRepository;
import com.trungpd.eventticketplatform.events.repository.PromotionRepository;
import com.trungpd.eventticketplatform.events.repository.CategoryRepository;
import com.trungpd.eventticketplatform.events.repository.ProvinceRepository;
import com.trungpd.eventticketplatform.events.repository.WardRepository;
import com.trungpd.eventticketplatform.events.specification.EventSpecification;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import com.trungpd.eventticketplatform.ticketing.dto.request.CreateTicketTypeRequest;
import com.trungpd.eventticketplatform.ticketing.dto.request.UpdateTicketTypeRequest;
import com.trungpd.eventticketplatform.ticketing.entity.TicketType;
import com.trungpd.eventticketplatform.ticketing.mapper.TicketTypeMapper;
import com.trungpd.eventticketplatform.ticketing.repository.TicketTypeRepository;
import com.trungpd.eventticketplatform.ticketing.service.ITicketService;
import com.trungpd.eventticketplatform.ticketing.service.TicketQrService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService implements IEventService {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;
    private final EventSettingRepository eventSettingRepository;
    private final EventSettingMapper eventSettingMapper;
    private final EventPayoutInfoRepository eventPayoutInfoRepository;
    private final EventPayoutInfoMapper eventPayoutInfoMapper;
    private final CategoryRepository categoryRepository;
    private final ProvinceRepository provinceRepository;
    private final WardRepository wardRepository;
    private final IFeePolicyService feePolicyService;
    private final ICategoryService categoryService;
    private final IProvinceService provinceService;
    private final IWardService wardService;
    private final CategoryMapper categoryMapper;
    private final LocationMapper locationMapper;
    private final TicketTypeRepository ticketTypeRepository;
    private final TicketTypeMapper ticketTypeMapper;
    private final PromotionRepository promotionRepository;
    private final PromotionMapper promotionMapper;
    private final IUserService userService;
    private final ITicketService ticketService;
    private final PaginationMapper paginationMapper;
    private final IFileUploadService fileUploadService;
    private final FileRepository fileRepository;
    private final TicketQrService ticketQrService;

    @Transactional
    public EventResponse createEvent(Long userId, CreateEventRequest request) {
        User user = userService.findById(userId);

        validateEventTimes(request.getStartTime(), request.getEndTime());
        validateTicketSalePeriod(
                request.getTicketSaleStartTime(),
                request.getTicketSaleEndTime(),
                request.getStartTime()
        );
        validateTicketTypes(request.getTicketTypes());

        FeePolicy defaultFeePolicy = feePolicyService.findDefaultActivePolicy();
        categoryService.findActiveById(request.getCategoryId());
        provinceService.findById(request.getProvinceId());
        wardService.findById(request.getWardId());

        Event event = eventMapper.toEntity(request);
        event.setOrganizerId(user.getId());
        event.setFeePolicyId(defaultFeePolicy.getId());
        event.setStatus(EventStatus.PENDING_REVIEW);

        Event saved = eventRepository.save(event);

        for (CreateTicketTypeRequest ticketTypeRequest : request.getTicketTypes()) {
            TicketType ticketType = ticketTypeMapper.toEntity(ticketTypeRequest);
            ticketType.setEventId(saved.getId());
            ticketType.setAvailableQuantity(ticketTypeRequest.getTotalQuantity());
            if (ticketType.getMinPerOrder() == null) {
                ticketType.setMinPerOrder(1);
            }
            if (ticketType.getMaxPerOrder() == null) {
                ticketType.setMaxPerOrder(ticketTypeRequest.getTotalQuantity());
            }
            ticketTypeRepository.save(ticketType);
        }

        if (request.getSettings() != null) {
            EventSetting setting = eventSettingMapper.toEntity(request.getSettings());
            setting.setEventId(saved.getId());
            eventSettingRepository.save(setting);
        }

        if (request.getPayoutInfo() != null) {
            EventPayoutInfo payoutInfo = eventPayoutInfoMapper.toEntity(request.getPayoutInfo());
            payoutInfo.setEventId(saved.getId());
            eventPayoutInfoRepository.save(payoutInfo);
        }

        linkEventImage(saved.getId(), request.getThumbnailFileId(), FileType.EVENT_THUMBNAIL, user.getEmail());
        linkEventImage(saved.getId(), request.getBannerFileId(), FileType.BANNER, user.getEmail());

        return enrichEventResponse(eventMapper.toResponse(saved));
    }

    @Transactional(readOnly = true)
    public PagedResponse<EventResponse> searchEvents(String title,
                                                      LocalDateTime fromDate, LocalDateTime toDate,
                                                      EventStatus status, TimeFilter timeFilter,
                                                      Long categoryId, Long provinceId,
                                                      Long minPrice, Long maxPrice,
                                                      Pageable pageable) {
        // Public listings only show published events that have not started yet and
        // whose ticket sale period is still open. Ongoing events are excluded
        // because they are no longer valuable for ticket purchasing.
        Specification<Event> spec = Specification.where(EventSpecification.hasStatus(EventStatus.PUBLISHED))
                .and(EventSpecification.startTimeGreaterThan(LocalDateTime.now()));

        if (title != null && !title.isBlank()) {
            spec = spec.and(EventSpecification.hasTitle(title));
        }
        if (fromDate != null) {
            spec = spec.and(EventSpecification.startTimeGreaterThanOrEqual(fromDate));
        }
        if (toDate != null) {
            spec = spec.and(EventSpecification.startTimeLessThanOrEqual(toDate));
        }
        if (timeFilter != null) {
            spec = spec.and(EventSpecification.hasTimeFilter(timeFilter));
        }
        if (categoryId != null) {
            spec = spec.and(EventSpecification.hasCategory(categoryId));
        }
        if (provinceId != null) {
            spec = spec.and(EventSpecification.hasProvince(provinceId));
        }
        if (minPrice != null) {
            spec = spec.and(EventSpecification.hasMinPrice(minPrice));
        }
        if (maxPrice != null) {
            spec = spec.and(EventSpecification.hasMaxPrice(maxPrice));
        }

        LocalDateTime now = LocalDateTime.now();
        // Only show events whose ticket sale period is still open.
        spec = spec.and(EventSpecification.ticketSaleEndTimeGreaterThan(now));
        spec = spec.and(EventSpecification.endedWithinDays(now, 7));
        spec = spec.and(EventSpecification.prioritizePublicEvents(now));

        Page<Event> page = eventRepository.findAll(spec, pageable);
        Page<EventResponse> responsePage = page.map(eventMapper::toResponse);
        enrichEventResponses(responsePage.getContent());
        return paginationMapper.toPagedResponse(responsePage);
    }

    @Transactional(readOnly = true)
    public PagedResponse<EventResponse> searchAdminEvents(String title, Long categoryId, Long provinceId,
                                                           EventStatus status, TimeFilter timeFilter,
                                                           Pageable pageable) {
        Specification<Event> spec = Specification.where(null);

        if (status != null) {
            spec = spec.and(EventSpecification.hasStatus(status));
        }
        if (title != null && !title.isBlank()) {
            spec = spec.and(EventSpecification.hasTitle(title));
        }
        if (timeFilter != null) {
            spec = spec.and(EventSpecification.hasTimeFilter(timeFilter));
        }
        if (categoryId != null) {
            spec = spec.and(EventSpecification.hasCategory(categoryId));
        }
        if (provinceId != null) {
            spec = spec.and(EventSpecification.hasProvince(provinceId));
        }

        Page<Event> page = eventRepository.findAll(spec, pageable);
        Page<EventResponse> responsePage = page.map(eventMapper::toResponse);
        enrichEventResponses(responsePage.getContent());
        return paginationMapper.toPagedResponse(responsePage);
    }

    @Cacheable(value = "events", key = "#id")
    @Transactional(readOnly = true)
    public EventDetailResponse getEventDetail(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));
        if (event.getStatus() != EventStatus.PUBLISHED && event.getStatus() != EventStatus.ONGOING) {
            throw new BusinessException("error.event.not-published");
        }

        EventDetailResponse response = eventMapper.toDetailResponse(event);
        response.setTicketTypes(ticketTypeRepository.findByEventId(id).stream()
                .map(ticketTypeMapper::toResponse)
                .toList());

        return sanitizePublicEventDetail(enrichEventDetailResponse(response));
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getAdminEventDetail(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        return buildEventDetail(event);
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getOrganizerEventDetail(Long userId, Long id) {
        User user = userService.findById(userId);
        Event event = findEventById(id);

        validateEventOwnership(event, user.getId());

        return buildEventDetail(event);
    }

    private EventDetailResponse buildEventDetail(Event event) {
        EventDetailResponse response = eventMapper.toDetailResponse(event);
        response.setTicketTypes(ticketTypeRepository.findByEventId(event.getId()).stream()
                .map(ticketTypeMapper::toResponse)
                .toList());
        response.setActivePromotions(getActivePromotions(event.getId()));
        return enrichEventDetailResponse(response);
    }

    @CacheEvict(value = "events", key = "#id")
    @Transactional
    public EventResponse updateEvent(Long userId, Long id, UpdateEventRequest request) {
        User user = userService.findById(userId);
        Event event = findEventById(id);

        validateEventOwnership(event, user.getId());
        validateEventEditable(event);

        boolean timesChanged = request.getStartTime() != null || request.getEndTime() != null;
        boolean saleTimesChanged = request.getTicketSaleStartTime() != null || request.getTicketSaleEndTime() != null;

        LocalDateTime startTime = request.getStartTime() != null ? request.getStartTime() : event.getStartTime();
        LocalDateTime endTime = request.getEndTime() != null ? request.getEndTime() : event.getEndTime();
        LocalDateTime saleStart = request.getTicketSaleStartTime() != null ? request.getTicketSaleStartTime() : event.getTicketSaleStartTime();
        LocalDateTime saleEnd = request.getTicketSaleEndTime() != null ? request.getTicketSaleEndTime() : event.getTicketSaleEndTime();

        if (timesChanged) {
            validateUpdatedEventTimes(startTime, endTime);
        }
        if (timesChanged || saleTimesChanged) {
            validateTicketSalePeriod(saleStart, saleEnd, startTime);
        }

        eventMapper.updateEntityFromRequest(request, event);

        if (request.getCategoryId() != null) {
            categoryService.findActiveById(request.getCategoryId());
        }
        if (request.getProvinceId() != null) {
            provinceService.findById(request.getProvinceId());
        }
        if (request.getWardId() != null) {
            wardService.findById(request.getWardId());
        }

        Event updated = eventRepository.save(event);
        updated.setStatus(EventStatus.PENDING_REVIEW);
        eventRepository.save(updated);

        if (request.getSettings() != null) {
            EventSetting setting = eventSettingRepository.findById(updated.getId())
                    .orElseGet(() -> {
                        EventSetting created = new EventSetting();
                        created.setEventId(updated.getId());
                        return created;
                    });
            eventSettingMapper.updateEntityFromRequest(request.getSettings(), setting);
            eventSettingRepository.save(setting);
        }

        if (request.getPayoutInfo() != null) {
            EventPayoutInfo payoutInfo = eventPayoutInfoRepository.findByEventId(updated.getId())
                    .orElseGet(() -> {
                        EventPayoutInfo created = new EventPayoutInfo();
                        created.setEventId(updated.getId());
                        return created;
                    });
            eventPayoutInfoMapper.updateEntityFromRequest(request.getPayoutInfo(), payoutInfo);
            eventPayoutInfoRepository.save(payoutInfo);
        }

        if (request.getTicketTypes() != null) {
            syncTicketTypes(updated.getId(), request.getTicketTypes());
        }

        Long currentThumbnailId = findEventImageFileId(id, FileType.EVENT_THUMBNAIL);
        Long currentBannerId = findEventImageFileId(id, FileType.BANNER);

        if (request.getThumbnailFileId() != null
                && !request.getThumbnailFileId().equals(currentThumbnailId)) {
            if (currentThumbnailId != null) {
                fileUploadService.unlinkFromEvent(currentThumbnailId);
            }
            linkEventImage(updated.getId(), request.getThumbnailFileId(),
                    FileType.EVENT_THUMBNAIL, user.getEmail());
        }

        if (request.getBannerFileId() != null
                && !request.getBannerFileId().equals(currentBannerId)) {
            if (currentBannerId != null) {
                fileUploadService.unlinkFromEvent(currentBannerId);
            }
            linkEventImage(updated.getId(), request.getBannerFileId(),
                    FileType.BANNER, user.getEmail());
        }

        return enrichEventResponse(eventMapper.toResponse(updated));
    }

    @CacheEvict(value = "events", key = "#event.id")
    @Transactional
    public void applyPublishedEventUpdate(Long adminUserId, Event event, PublishedEventUpdateRequest request) {
        userService.findById(adminUserId);
        User organizer = userService.findById(event.getOrganizerId());

        if (request.getDescription() != null) {
            event.setDescription(request.getDescription());
        }
        if (request.getCategoryId() != null) {
            categoryService.findActiveById(request.getCategoryId());
            event.setCategoryId(request.getCategoryId());
        }

        Event updated = eventRepository.save(event);

        if (request.getSettings() != null) {
            EventSetting setting = eventSettingRepository.findById(updated.getId())
                    .orElseGet(() -> {
                        EventSetting created = new EventSetting();
                        created.setEventId(updated.getId());
                        return created;
                    });
            eventSettingMapper.updateEntityFromRequest(request.getSettings(), setting);
            eventSettingRepository.save(setting);
        }

        if (request.getPayoutInfo() != null) {
            EventPayoutInfo payoutInfo = eventPayoutInfoRepository.findByEventId(updated.getId())
                    .orElseGet(() -> {
                        EventPayoutInfo created = new EventPayoutInfo();
                        created.setEventId(updated.getId());
                        return created;
                    });
            eventPayoutInfoMapper.updateEntityFromRequest(request.getPayoutInfo(), payoutInfo);
            eventPayoutInfoRepository.save(payoutInfo);
        }

        Long currentThumbnailId = findEventImageFileId(updated.getId(), FileType.EVENT_THUMBNAIL);
        Long currentBannerId = findEventImageFileId(updated.getId(), FileType.BANNER);

        if (request.getThumbnailFileId() != null
                && !request.getThumbnailFileId().equals(currentThumbnailId)) {
            if (currentThumbnailId != null) {
                fileUploadService.unlinkFromEvent(currentThumbnailId);
            }
            linkEventImage(updated.getId(), request.getThumbnailFileId(),
                    FileType.EVENT_THUMBNAIL, organizer.getEmail());
        }

        if (request.getBannerFileId() != null
                && !request.getBannerFileId().equals(currentBannerId)) {
            if (currentBannerId != null) {
                fileUploadService.unlinkFromEvent(currentBannerId);
            }
            linkEventImage(updated.getId(), request.getBannerFileId(),
                    FileType.BANNER, organizer.getEmail());
        }
    }

    @Transactional
    public EventResponse requestPublish(Long userId, Long id) {
        User user = userService.findById(userId);
        Event event = findEventById(id);

        validateEventOwnership(event, user.getId());
        validateEventEditable(event);
        validateHasTicketTypes(id);
        event.setStatus(EventStatus.PENDING_REVIEW);
        Event updated = eventRepository.save(event);
        return enrichEventResponse(eventMapper.toResponse(updated));
    }

    @CacheEvict(value = "events", key = "#id")
    @Transactional
    public EventResponse updateEventFeePolicy(Long id, UpdateEventFeePolicyRequest request) {
        Event event = findEventById(id);

        if (event.getStatus() != EventStatus.PENDING_REVIEW) {
            throw new BusinessException("error.event.not-editable");
        }

        FeePolicy feePolicy = feePolicyService.findActiveById(request.getFeePolicyId());
        event.setFeePolicyId(feePolicy.getId());

        Event updated = eventRepository.save(event);
        return enrichEventResponse(eventMapper.toResponse(updated));
    }

    @CacheEvict(value = "events", key = "#id")
    @Transactional
    public EventResponse publishEvent(Long id) {
        Event event = findEventById(id);

        if (event.getStatus() != EventStatus.PENDING_REVIEW) {
            throw new BusinessException("error.event.invalid-status");
        }

        validateHasTicketTypes(id);
        ticketService.materializeWarmBatch(id);

        FeePolicy feePolicy;
        try {
            feePolicy = feePolicyService.findActiveById(event.getFeePolicyId());
        } catch (NotFoundException ex) {
            throw new BusinessException("error.event.fee-policy-inactive");
        }
        event.setOrganizerCommissionRateSnapshot(feePolicy.getOrganizerCommissionRate());
        event.setCustomerFeeRateSnapshot(feePolicy.getCustomerFeeRate());
        event.setCustomerFlatFeeSnapshot(feePolicy.getCustomerFlatFee());

        if (event.getSecretKey() == null || event.getSecretKey().isBlank()) {
            event.setSecretKey(ticketQrService.generateSecretKey());
        }

        event.setStatus(EventStatus.PUBLISHED);
        Event updated = eventRepository.save(event);
        return enrichEventResponse(eventMapper.toResponse(updated));
    }

    @CacheEvict(value = "events", key = "#id")
    @Transactional
    public EventResponse closeEvent(Long id) {
        Event event = findEventById(id);

        if (event.getStatus() != EventStatus.PUBLISHED && event.getStatus() != EventStatus.ONGOING) {
            throw new BusinessException("error.event.invalid-status");
        }

        ticketService.closeTicketSales(id);

        event.setStatus(EventStatus.CLOSED);
        Event updated = eventRepository.save(event);
        return enrichEventResponse(eventMapper.toResponse(updated));
    }

    @CacheEvict(value = "events", allEntries = true)
    @Transactional
    public int startOngoingEvents() {
        LocalDateTime now = LocalDateTime.now();
        List<Event> events = eventRepository.findByStatusAndStartTimeLessThanEqual(
                EventStatus.PUBLISHED, now);

        if (events.isEmpty()) {
            return 0;
        }

        events.forEach(event -> event.setStatus(EventStatus.ONGOING));
        eventRepository.saveAll(events);

        log.info("Started {} event(s) to ONGOING status", events.size());
        return events.size();
    }

    @CacheEvict(value = "events", allEntries = true)
    @Transactional
    public int finishEvents() {
        LocalDateTime now = LocalDateTime.now();
        List<Event> events = eventRepository.findByStatusAndEndTimeLessThanEqual(
                EventStatus.ONGOING, now);

        if (events.isEmpty()) {
            return 0;
        }

        events.forEach(event -> event.setStatus(EventStatus.CLOSED));
        eventRepository.saveAll(events);

        log.info("Closed {} finished event(s)", events.size());
        return events.size();
    }

    @CacheEvict(value = "events", key = "#id")
    @Transactional
    public EventResponse updateEventStatus(Long id, UpdateEventStatusRequest request) {
        Event event = findEventById(id);
        EventStatus currentStatus = event.getStatus();
        EventStatus targetStatus = request.getStatus();

        if (currentStatus == targetStatus) {
            return enrichEventResponse(eventMapper.toResponse(event));
        }

        return switch (targetStatus) {
            case PUBLISHED -> {
                if (currentStatus != EventStatus.PENDING_REVIEW) {
                    throw new BusinessException("error.event.invalid-status-transition",
                            new Object[]{currentStatus.name(), targetStatus.name()});
                }
                yield publishEvent(id);
            }
            case CLOSED -> {
                if (currentStatus != EventStatus.PUBLISHED) {
                    throw new BusinessException("error.event.invalid-status-transition",
                            new Object[]{currentStatus.name(), targetStatus.name()});
                }
                yield closeEvent(id);
            }
            case ONGOING -> throw new BusinessException("error.event.invalid-status-transition",
                    new Object[]{currentStatus.name(), targetStatus.name()});
            case PENDING -> throw new BusinessException("error.event.cannot-revert-to-pending");
            case PENDING_REVIEW -> throw new BusinessException("error.event.invalid-status-transition",
                    new Object[]{currentStatus.name(), targetStatus.name()});
        };
    }

    @Transactional(readOnly = true)
    public PagedResponse<EventResponse> getOrganizerEvents(Long userId, Pageable pageable) {
        User user = userService.findById(userId);
        Page<Event> page = eventRepository.findByOrganizerId(user.getId(), pageable);
        Page<EventResponse> responsePage = page.map(eventMapper::toResponse);
        enrichEventResponses(responsePage.getContent());
        return paginationMapper.toPagedResponse(responsePage);
    }

    @Transactional(readOnly = true)
    public Event findEventById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));
    }

    private void validateEventTimes(LocalDateTime startTime, LocalDateTime endTime) {
        LocalDateTime oneHourFromNow = LocalDateTime.now().plusHours(1);
        if (!startTime.isAfter(oneHourFromNow)) {
            throw new BusinessException("error.event.start-time-too-soon");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException("error.validation.end-time-after-start");
        }
    }

    private void validateUpdatedEventTimes(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null) {
            throw new BusinessException("error.validation.end-time-after-start");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException("error.validation.end-time-after-start");
        }
    }

    private void validateTicketSalePeriod(LocalDateTime saleStart, LocalDateTime saleEnd, LocalDateTime eventStart) {
        if (!saleEnd.isAfter(saleStart)) {
            throw new BusinessException("error.event.invalid-sale-period");
        }
        if (saleEnd.isAfter(eventStart)) {
            throw new BusinessException("error.event.sale-after-start");
        }
    }

    private void validateTicketTypes(List<CreateTicketTypeRequest> ticketTypes) {
        if (ticketTypes == null || ticketTypes.isEmpty()) {
            throw new BusinessException("error.event.ticket-types.empty");
        }

        Set<String> names = new HashSet<>();
        for (CreateTicketTypeRequest ticketType : ticketTypes) {
            String normalizedName = ticketType.getName() == null
                    ? ""
                    : ticketType.getName().trim().toLowerCase(Locale.ROOT);
            if (!names.add(normalizedName)) {
                throw new BusinessException("error.event.ticket-types.duplicate-name");
            }
            validateTicketTypeLimits(ticketType);
        }
    }

    private void validateTicketTypeLimits(CreateTicketTypeRequest ticketType) {
        int minPerOrder = ticketType.getMinPerOrder() == null ? 1 : ticketType.getMinPerOrder();
        int maxPerOrder = ticketType.getMaxPerOrder() == null
                ? ticketType.getTotalQuantity()
                : ticketType.getMaxPerOrder();
        if (minPerOrder > maxPerOrder || maxPerOrder > ticketType.getTotalQuantity()) {
            throw new BusinessException("error.ticket-type.order-limit.invalid");
        }
    }

    private void validateEventOwnership(Event event, Long userId) {
        if (!event.getOrganizerId().equals(userId)) {
            throw new BusinessException("error.event.not-owner");
        }
    }

    private void validateEventEditable(Event event) {
        if (event.getStatus() != EventStatus.PENDING_REVIEW && event.getStatus() != EventStatus.PENDING) {
            throw new BusinessException("error.event.not-editable");
        }

        if (event.getTicketSaleStartTime() != null
                && !LocalDateTime.now().isBefore(event.getTicketSaleStartTime())) {
            throw new BusinessException("error.event.sale-already-started");
        }
    }

    private void syncTicketTypes(Long eventId, List<UpdateTicketTypeRequest> requests) {
        if (requests.isEmpty()) {
            throw new BusinessException("error.event.ticket-types.empty");
        }

        List<TicketType> existing = ticketTypeRepository.findByEventId(eventId);
        Set<String> names = new HashSet<>();
        Set<Long> keptIds = new HashSet<>();

        for (UpdateTicketTypeRequest request : requests) {
            String normalizedName = request.getName() == null
                    ? ""
                    : request.getName().trim().toLowerCase(Locale.ROOT);
            if (!names.add(normalizedName)) {
                throw new BusinessException("error.event.ticket-types.duplicate-name");
            }

            int minPerOrder = request.getMinPerOrder() == null ? 1 : request.getMinPerOrder();
            int maxPerOrder = request.getMaxPerOrder() == null
                    ? request.getTotalQuantity()
                    : request.getMaxPerOrder();
            if (minPerOrder > maxPerOrder || maxPerOrder > request.getTotalQuantity()) {
                throw new BusinessException("error.ticket-type.order-limit.invalid");
            }

            TicketType ticketType;
            if (request.getId() != null) {
                ticketType = existing.stream()
                        .filter(item -> item.getId().equals(request.getId()))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException("error.event.ticket-types.not-found"));
                keptIds.add(ticketType.getId());
            } else {
                ticketType = new TicketType();
                ticketType.setEventId(eventId);
            }

            int sold = ticketType.getAvailableQuantity() == null
                    ? 0
                    : Math.max(0, ticketType.getTotalQuantity() - ticketType.getAvailableQuantity());
            if (request.getTotalQuantity() < sold) {
                throw new BusinessException("error.ticket-type.total-quantity.below-sold");
            }

            ticketType.setName(request.getName().trim());
            ticketType.setDescription(request.getDescription());
            ticketType.setPrice(request.getPrice());
            ticketType.setTotalQuantity(request.getTotalQuantity());
            ticketType.setAvailableQuantity(request.getTotalQuantity() - sold);
            ticketType.setMinPerOrder(minPerOrder);
            ticketType.setMaxPerOrder(maxPerOrder);
            ticketTypeRepository.save(ticketType);
        }

        existing.stream()
                .filter(item -> !keptIds.contains(item.getId()))
                .forEach(ticketTypeRepository::delete);
    }

    private void validateHasTicketTypes(Long eventId) {
        boolean hasTickets = ticketTypeRepository.existsByEventIdAndTotalQuantityGreaterThan(eventId, 0);
        if (!hasTickets) {
            throw new BusinessException("error.event.no-ticket-types");
        }
    }

    private List<PromotionResponse> getActivePromotions(Long eventId) {
        List<Promotion> promotions = promotionRepository.findActiveByEventId(eventId, LocalDateTime.now());
        return promotions.stream()
                .map(promotionMapper::toResponse)
                .toList();
    }

    public EventResponse enrichEventResponse(EventResponse response) {
        if (response == null) {
            return null;
        }
        enrichEventResponses(List.of(response));
        return response;
    }

    @Override
    public List<EventResponse> enrichEventResponses(List<EventResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            return responses;
        }

        Set<Long> eventIds = ids(responses.stream().map(EventResponse::getId).toList());
        Set<Long> categoryIds = ids(responses.stream()
                .map(EventResponse::getCategory)
                .map(category -> category == null ? null : category.getId())
                .toList());
        Set<Long> provinceIds = ids(responses.stream()
                .map(EventResponse::getProvince)
                .map(province -> province == null ? null : province.getId())
                .toList());
        Set<Long> wardIds = ids(responses.stream()
                .map(EventResponse::getWard)
                .map(ward -> ward == null ? null : ward.getId())
                .toList());

        Map<Long, Category> categories = byId(categoryRepository.findAllById(categoryIds));
        Map<Long, Province> provinces = byId(provinceRepository.findAllById(provinceIds));
        Map<Long, Ward> wards = byId(wardRepository.findAllById(wardIds));
        Map<EventFileKey, FileEntity> files = fileRepository
                .findByReferenceIdInAndReferenceTypeAndFileTypeIn(
                        eventIds, "EVENT", Set.of(FileType.EVENT_THUMBNAIL, FileType.BANNER))
                .stream()
                .collect(Collectors.toMap(
                        file -> new EventFileKey(file.getReferenceId(), file.getFileType()),
                        Function.identity(),
                        (first, ignored) -> first));
        Map<Long, List<TicketType>> ticketTypes = ticketTypeRepository.findByEventIdIn(eventIds).stream()
                .collect(Collectors.groupingBy(TicketType::getEventId));
        Map<Long, EventSetting> settings = eventSettingRepository.findAllById(eventIds).stream()
                .collect(Collectors.toMap(EventSetting::getEventId, Function.identity()));
        Map<Long, EventPayoutInfo> payoutInfos = eventPayoutInfoRepository.findByEventIdIn(eventIds).stream()
                .collect(Collectors.toMap(EventPayoutInfo::getEventId, Function.identity()));

        for (EventResponse response : responses) {
            if (response.getCategory() != null) {
                Category category = categories.get(response.getCategory().getId());
                if (category != null) response.setCategory(categoryMapper.toResponse(category));
            }
            if (response.getProvince() != null) {
                Province province = provinces.get(response.getProvince().getId());
                if (province != null) response.setProvince(locationMapper.toProvinceResponse(province));
            }
            if (response.getWard() != null) {
                Ward ward = wards.get(response.getWard().getId());
                if (ward != null) response.setWard(locationMapper.toWardResponse(ward));
            }

            FileEntity thumbnail = files.get(new EventFileKey(response.getId(), FileType.EVENT_THUMBNAIL));
            FileEntity banner = files.get(new EventFileKey(response.getId(), FileType.BANNER));
            response.setThumbnailFileId(thumbnail == null ? null : thumbnail.getId());
            response.setThumbnailUrl(thumbnail == null ? null : thumbnail.getUrl());
            response.setBannerFileId(banner == null ? null : banner.getId());
            response.setBannerUrl(banner == null ? null : banner.getUrl());
            response.setTicketTypes(ticketTypes.getOrDefault(response.getId(), Collections.emptyList()).stream()
                    .map(ticketTypeMapper::toResponse)
                    .toList());

            EventSetting setting = settings.get(response.getId());
            if (setting != null) response.setSettings(eventSettingMapper.toResponse(setting));
            EventPayoutInfo payoutInfo = payoutInfos.get(response.getId());
            if (payoutInfo != null) response.setPayoutInfo(eventPayoutInfoMapper.toResponse(payoutInfo));
        }
        return responses;
    }

    private <T extends com.trungpd.eventticketplatform.common.entity.BaseEntity> Map<Long, T> byId(Iterable<T> entities) {
        Map<Long, T> result = new java.util.HashMap<>();
        entities.forEach(entity -> result.put(entity.getId(), entity));
        return result;
    }

    private Set<Long> ids(Collection<Long> ids) {
        return ids.stream().filter(java.util.Objects::nonNull).collect(Collectors.toSet());
    }

    private record EventFileKey(Long eventId, FileType fileType) {
    }

    private EventDetailResponse enrichEventDetailResponse(EventDetailResponse response) {
        if (response == null) {
            return null;
        }
        if (response.getCategory() != null && response.getCategory().getId() != null) {
            CategoryResponse category = categoryMapper.toResponse(categoryService.findById(response.getCategory().getId()));
            response.setCategory(category);
        }
        if (response.getProvince() != null && response.getProvince().getId() != null) {
            ProvinceResponse province = locationMapper.toProvinceResponse(provinceService.findById(response.getProvince().getId()));
            response.setProvince(province);
        }
        if (response.getWard() != null && response.getWard().getId() != null) {
            WardResponse ward = locationMapper.toWardResponse(wardService.findById(response.getWard().getId()));
            response.setWard(ward);
        }

        Long thumbnailFileId = findEventImageFileId(response.getId(), FileType.EVENT_THUMBNAIL);
        Long bannerFileId = findEventImageFileId(response.getId(), FileType.BANNER);
        response.setThumbnailFileId(thumbnailFileId);
        response.setBannerFileId(bannerFileId);
        response.setThumbnailUrl(fileUploadService.getFileUrl(thumbnailFileId));
        response.setBannerUrl(fileUploadService.getFileUrl(bannerFileId));

        eventSettingRepository.findById(response.getId())
                .map(eventSettingMapper::toResponse)
                .ifPresent(response::setSettings);
        eventPayoutInfoRepository.findByEventId(response.getId())
                .map(eventPayoutInfoMapper::toResponse)
                .ifPresent(response::setPayoutInfo);

        return response;
    }

    /**
     * Defense in depth for the unauthenticated event-detail endpoint. The public
     * response must remain safe even if its controller loses the Public JsonView.
     */
    private EventDetailResponse sanitizePublicEventDetail(EventDetailResponse response) {
        response.setThumbnailFileId(null);
        response.setBannerFileId(null);
        response.setOrganizerId(null);
        response.setFeePolicyId(null);
        response.setWardId(null);
        response.setFeePolicySnapshot(null);
        response.setActivePromotions(null);
        response.setSettings(null);
        response.setPayoutInfo(null);
        return response;
    }

    private void linkEventImage(Long eventId, Long fileId, FileType expectedType, String uploadedByEmail) {
        fileUploadService.validateEventImage(fileId, expectedType, uploadedByEmail);
        fileUploadService.linkToEvent(fileId, eventId);
    }

    private Long findEventImageFileId(Long eventId, FileType fileType) {
        return fileUploadService.findByReferenceIdAndType(eventId, fileType)
                .map(FileEntity::getId)
                .orElse(null);
    }

}
