package com.trungpd.eventticketplatform.finance.payout;

public enum PayoutStatus {
    /** Organizer đã gửi yêu cầu, đang chờ admin kiểm tra và duyệt. */
    PENDING,

    /** Admin đã duyệt số tiền, đang chờ thực hiện chuyển khoản. */
    APPROVED,

    /** Lệnh chuyển khoản đã được ghi nhận, đang chờ đối soát kết quả ngân hàng. */
    PROCESSING,

    /** Chuyển khoản không thành công; admin có thể sửa thông tin và thử lại. */
    FAILED,

    /** Admin từ chối yêu cầu payout; đây là trạng thái kết thúc. */
    REJECTED,

    /** Chuyển khoản đã được đối soát thành công; đây là trạng thái kết thúc. */
    PAID,

    /** Organizer đã chủ động huỷ khi yêu cầu còn chờ duyệt. */
    CANCELLED
}
