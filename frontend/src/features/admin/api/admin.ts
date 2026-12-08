// project-imports
import axios from 'utils/axios';

// types
import {
  AdminEvent,
  AdminEventDetail,
  Category,
  FeePolicy,
  PagedResponse,
  SearchAdminEventsParams,
  UpdateEventFeePolicyPayload,
  UpdateEventStatusPayload,
  Checker,
  CreateCheckerPayload,
  EventCheckerAssignment,
  UserStatus
} from '../types/admin';

// ==============================|| ADMIN API ||============================== //

export const searchAdminEvents = async (params: SearchAdminEventsParams = {}): Promise<PagedResponse<AdminEvent>> => {
  const response = await axios.get('/api/v1/admin/events', { params });
  return response.data as PagedResponse<AdminEvent>;
};

export const getEventDetail = async (id: number): Promise<AdminEventDetail> => {
  const response = await axios.get(`/api/v1/admin/events/${id}`);
  return response.data as AdminEventDetail;
};

export const updateEventStatus = async (id: number, payload: UpdateEventStatusPayload): Promise<AdminEvent> => {
  const response = await axios.put(`/api/v1/admin/events/${id}/status`, payload);
  return response.data as AdminEvent;
};

export const updateEventFeePolicy = async (id: number, payload: UpdateEventFeePolicyPayload): Promise<AdminEvent> => {
  const response = await axios.put(`/api/v1/admin/events/${id}/fee-policy`, payload);
  return response.data as AdminEvent;
};

export const getCategoriesAdmin = async (): Promise<Category[]> => {
  const response = await axios.get('/api/v1/admin/categories');
  return response.data as Category[];
};

export const createCategory = async (payload: Omit<Category, 'id'>): Promise<Category> => {
  const response = await axios.post('/api/v1/admin/categories', payload);
  return response.data as Category;
};

export const updateCategory = async (id: number, payload: Omit<Category, 'id'>): Promise<Category> => {
  const response = await axios.put(`/api/v1/admin/categories/${id}`, payload);
  return response.data as Category;
};

export const getFeePolicies = async (): Promise<FeePolicy[]> => {
  const response = await axios.get('/api/v1/admin/fee-policies');
  return response.data as FeePolicy[];
};

export const createFeePolicy = async (payload: Omit<FeePolicy, 'id'>): Promise<FeePolicy> => {
  const response = await axios.post('/api/v1/admin/fee-policies', payload);
  return response.data as FeePolicy;
};

export const updateFeePolicy = async (id: number, payload: Omit<FeePolicy, 'id'>): Promise<FeePolicy> => {
  const response = await axios.put(`/api/v1/admin/fee-policies/${id}`, payload);
  return response.data as FeePolicy;
};

export const getCheckers = async (): Promise<Checker[]> => {
  const response = await axios.get('/api/v1/admin/checkers');
  return response.data as Checker[];
};

export const createChecker = async (payload: CreateCheckerPayload): Promise<Checker> => {
  const response = await axios.post('/api/v1/admin/checkers', payload);
  return response.data as Checker;
};

export const updateCheckerStatus = async (id: number, status: UserStatus): Promise<Checker> => {
  const response = await axios.put(`/api/v1/admin/checkers/${id}/status`, { status });
  return response.data as Checker;
};

export const getEventCheckers = async (eventId: number): Promise<EventCheckerAssignment[]> => {
  const response = await axios.get(`/api/v1/admin/events/${eventId}/checkers`);
  return response.data as EventCheckerAssignment[];
};

export const assignEventChecker = async (eventId: number, checkerId: number): Promise<EventCheckerAssignment> => {
  const response = await axios.post(`/api/v1/admin/events/${eventId}/checkers`, { checkerId });
  return response.data as EventCheckerAssignment;
};

export const removeEventChecker = async (eventId: number, checkerId: number): Promise<void> => {
  await axios.delete(`/api/v1/admin/events/${eventId}/checkers/${checkerId}`);
};
