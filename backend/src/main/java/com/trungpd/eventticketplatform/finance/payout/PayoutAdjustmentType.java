package com.trungpd.eventticketplatform.finance.payout;

public enum PayoutAdjustmentType {
    /** Trừ khoản tiền đã hoặc sẽ hoàn lại cho người mua vé. */
    REFUND,

    /** Trừ khoản dự phòng được giữ lại để xử lý khiếu nại, hoàn tiền hoặc rủi ro phát sinh. */
    RESERVE,

    /** Khoản cộng thủ công, ví dụ bù sai lệch hoặc hoàn lại khoản đã khấu trừ nhầm. */
    MANUAL_CREDIT
}
