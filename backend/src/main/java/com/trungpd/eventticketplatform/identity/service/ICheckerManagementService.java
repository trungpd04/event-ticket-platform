package com.trungpd.eventticketplatform.identity.service;

import com.trungpd.eventticketplatform.identity.dto.request.CreateCheckerRequest;
import com.trungpd.eventticketplatform.identity.dto.request.UpdateCheckerStatusRequest;
import com.trungpd.eventticketplatform.identity.dto.response.UserResponse;

import java.util.List;

public interface ICheckerManagementService {

    List<UserResponse> findAllCheckers(Long organizerId);

    UserResponse createChecker(Long organizerId, CreateCheckerRequest request);

    UserResponse updateStatus(Long organizerId, Long checkerId, UpdateCheckerStatusRequest request);
}
