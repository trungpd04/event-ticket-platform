// project-imports
import axios from 'utils/axios';

// types
import { PagedResponse } from 'types/organizer';

// ==============================|| ORGANIZER PAYOUT API ||============================== //

export interface PayoutSummary {
  eventId: number;
  eventTitle: string;
  eventStatus: string;
  canRequest: boolean;
  reason: string | null;
  holdUntil: string;
  orderCount: number;
  grossTicketAmount: number;
  discountAmount: number;
  grossRevenue: number;
  platformFee: number;
  commissionFee: number;
  netRevenue: number;
  existingPayout: Payout | null;
}

export type PayoutStatus = 'PENDING' | 'APPROVED' | 'PROCESSING' | 'FAILED' | 'REJECTED' | 'PAID' | 'CANCELLED';

export const PAYOUT_STATUS_LABELS: Record<PayoutStatus, string> = {
  PENDING: 'Chờ duyệt',
  APPROVED: 'Đã duyệt - chờ chuyển khoản',
  PROCESSING: 'Đang chuyển khoản - chờ đối soát',
  FAILED: 'Chuyển khoản thất bại',
  REJECTED: 'Đã từ chối',
  PAID: 'Đã thanh toán',
  CANCELLED: 'Đã huỷ'
};
export type PayoutAdjustmentType = 'REFUND' | 'RESERVE' | 'MANUAL_CREDIT';

export const PAYOUT_ADJUSTMENT_LABELS: Record<PayoutAdjustmentType, string> = {
  REFUND: 'Khấu trừ hoàn vé',
  RESERVE: 'Giữ lại khoản dự phòng',
  MANUAL_CREDIT: 'Điều chỉnh tăng thủ công'
};

export const PAYOUT_ADJUSTMENT_SIGNS: Record<PayoutAdjustmentType, 1 | -1> = {
  REFUND: -1,
  RESERVE: -1,
  MANUAL_CREDIT: 1
};

export interface PayoutAdjustment {
  id: number;
  type: PayoutAdjustmentType;
  amount: number;
  reason: string;
  createdBy: number;
  createdAt: string;
}

export interface PayoutStatusHistory {
  fromStatus: PayoutStatus | null;
  toStatus: PayoutStatus;
  actorId: number;
  reason: string | null;
  createdAt: string;
}

export interface Payout {
  id: number;
  requestCode: string;
  eventId: number;
  eventTitle: string;
  status: PayoutStatus;
  orderCount: number;
  grossTicketAmount: number;
  discountAmount: number;
  grossRevenue: number;
  platformFee: number;
  commissionFee: number;
  netRevenue: number;
  approvedNetAmount: number;
  eventEndTimeSnapshot: string;
  holdUntil: string;
  bankName: string;
  accountNumber: string;
  accountHolder: string;
  note: string;
  rejectionReason: string;
  approvedBy: number;
  approvedAt: string;
  paidAt: string;
  initiatedBy: number;
  initiatedAt: string;
  failedAt: string;
  failureReason: string;
  reconciledBy: number;
  reconciledAt: string;
  sourceBankCode: string;
  transactionRef: string;
  proofFileId: number;
  createdAt: string;
  updatedAt: string;
  adjustments: PayoutAdjustment[];
  statusHistory: PayoutStatusHistory[];
}

export const getPayoutSummary = async (eventId: number): Promise<PayoutSummary> => {
  const response = await axios.get('/api/v1/organizer/payout-requests/summary', { params: { eventId } });
  return response.data as PayoutSummary;
};

export const createPayoutRequest = async (eventId: number, note?: string): Promise<Payout> => {
  const response = await axios.post('/api/v1/organizer/payout-requests', { eventId, note });
  return response.data as Payout;
};

export const getMyPayoutRequests = async (params?: {
  status?: PayoutStatus;
  page?: number;
  size?: number;
}): Promise<PagedResponse<Payout>> => {
  const response = await axios.get('/api/v1/organizer/payout-requests', { params });
  return response.data as PagedResponse<Payout>;
};

export const cancelPayoutRequest = async (id: number): Promise<Payout> => {
  const response = await axios.post(`/api/v1/organizer/payout-requests/${id}/cancel`);
  return response.data as Payout;
};
