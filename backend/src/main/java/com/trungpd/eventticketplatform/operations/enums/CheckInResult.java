package com.trungpd.eventticketplatform.operations.enums;

public enum CheckInResult {
    SUCCESS,
    DUPLICATE_SCAN,
    INVALID_QR,
    INVALID_SIGNATURE,
    EVENT_NOT_ONGOING,
    EVENT_NOT_FOUND,
    NOT_ASSIGNED,
    TICKET_NOT_FOUND,
    TICKET_MISMATCH,
    NOT_PAID,
    RATE_LIMITED,
    ERROR
}
