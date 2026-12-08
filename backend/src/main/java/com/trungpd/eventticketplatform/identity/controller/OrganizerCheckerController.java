package com.trungpd.eventticketplatform.identity.controller;

import com.trungpd.eventticketplatform.common.response.ApiResponse;
import com.trungpd.eventticketplatform.identity.dto.request.CreateCheckerRequest;
import com.trungpd.eventticketplatform.identity.dto.request.UpdateCheckerStatusRequest;
import com.trungpd.eventticketplatform.identity.dto.response.UserResponse;
import com.trungpd.eventticketplatform.identity.service.ICheckerManagementService;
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
@RequestMapping("/api/v1/organizer/checkers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ORGANIZER')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Organizer Checker", description = "API để ban tổ chức quản lý nhân viên soát vé riêng")
public class OrganizerCheckerController {

    private final ICheckerManagementService checkerManagementService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getCheckers(
            @AuthenticationPrincipal Long organizerId) {
        return ResponseEntity.ok(ApiResponse.success(checkerManagementService.findAllCheckers(organizerId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createChecker(
            @AuthenticationPrincipal Long organizerId,
            @Valid @RequestBody CreateCheckerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(checkerManagementService.createChecker(organizerId, request)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateCheckerStatus(
            @AuthenticationPrincipal Long organizerId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCheckerStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                checkerManagementService.updateStatus(organizerId, id, request)));
    }
}
