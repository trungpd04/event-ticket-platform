package com.trungpd.eventticketplatform.events.controller;

import com.trungpd.eventticketplatform.common.response.ApiResponse;
import com.trungpd.eventticketplatform.events.dto.request.AssignCheckerRequest;
import com.trungpd.eventticketplatform.events.dto.response.EventCheckerResponse;
import com.trungpd.eventticketplatform.events.service.IEventCheckerService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/organizer/events/{eventId}/checkers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ORGANIZER')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Organizer Event Checker", description = "API phân công checker vào sự kiện thuộc ban tổ chức")
public class OrganizerEventCheckerController {

    private final IEventCheckerService eventCheckerService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<EventCheckerResponse>>> getEventCheckers(
            @AuthenticationPrincipal Long organizerId,
            @PathVariable Long eventId) {
        return ResponseEntity.ok(ApiResponse.success(
                eventCheckerService.findCheckersByEvent(organizerId, eventId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EventCheckerResponse>> assignChecker(
            @AuthenticationPrincipal Long organizerId,
            @PathVariable Long eventId,
            @Valid @RequestBody AssignCheckerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                eventCheckerService.assignChecker(organizerId, eventId, request)));
    }

    @DeleteMapping("/{checkerId}")
    public ResponseEntity<ApiResponse<Void>> removeChecker(
            @AuthenticationPrincipal Long organizerId,
            @PathVariable Long eventId,
            @PathVariable Long checkerId) {
        eventCheckerService.removeChecker(organizerId, eventId, checkerId);
        return ResponseEntity.ok(ApiResponse.success("success.operation.completed", null));
    }
}
