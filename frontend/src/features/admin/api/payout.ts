// project-imports
import axios from 'utils/axios';

// types
import { PagedResponse } from 'types/organizer';
import { Payout, PayoutAdjustmentType, PayoutStatus } from 'features/organizer/api/payout';

// ==============================|| ADMIN PAYOUT API ||============================== //

export const getPayoutRequests = async (params?: {
  status?: PayoutStatus;
  organizerId?: number;
  eventId?: number;
  page?: number;
  size?: number;
}): Promise<PagedResponse<Payout>> => {
  const response = await axios.get('/api/v1/admin/payout-requests', { params });
  return response.data as PagedResponse<Payout>;
};

export const getPayoutRequest = async (id: number): Promise<Payout> => {
  const response = await axios.get(`/api/v1/admin/payout-requests/${id}`);
  return response.data as Payout;
};

export interface PayoutAdjustmentInput {
  type: PayoutAdjustmentType;
  amount: number;
  reason: string;
}

export const approvePayoutRequest = async (id: number, adjustments: PayoutAdjustmentInput[], note?: string): Promise<Payout> => {
  const response = await axios.post(`/api/v1/admin/payout-requests/${id}/approve`, { adjustments, note });
  return response.data as Payout;
};

export const rejectPayoutRequest = async (id: number, reason: string): Promise<Payout> => {
  const response = await axios.post(`/api/v1/admin/payout-requests/${id}/reject`, { reason });
  return response.data as Payout;
};

export const processPayout = async (
  id: number,
  transactionRef: string,
  initiatedAt: string,
  proofFileId: number,
  sourceBankCode: string
): Promise<Payout> => {
  const response = await axios.post(`/api/v1/admin/payout-requests/${id}/process`, {
    transactionRef,
    initiatedAt,
    proofFileId,
    sourceBankCode
  });
  return response.data as Payout;
};

export const confirmPayoutPaid = async (id: number, paidAt: string): Promise<Payout> => {
  const response = await axios.post(`/api/v1/admin/payout-requests/${id}/confirm-paid`, { paidAt });
  return response.data as Payout;
};

export const markPayoutFailed = async (id: number, reason: string): Promise<Payout> => {
  const response = await axios.post(`/api/v1/admin/payout-requests/${id}/mark-failed`, { reason });
  return response.data as Payout;
};

export const retryPayout = async (id: number): Promise<Payout> => {
  const response = await axios.post(`/api/v1/admin/payout-requests/${id}/retry`);
  return response.data as Payout;
};

export const exportPayouts = async (status?: PayoutStatus): Promise<void> => {
  const response = await axios.get('/api/v1/admin/payout-requests/export', { params: { status }, responseType: 'blob' });
  const url = URL.createObjectURL(response.data as Blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `payouts-${new Date().toISOString().slice(0, 10)}.csv`;
  link.click();
  URL.revokeObjectURL(url);
};

export const getPendingPayoutCount = async (): Promise<number> => {
  const response = await axios.get('/api/v1/admin/payout-requests/pending-count');
  return response.data as number;
};
