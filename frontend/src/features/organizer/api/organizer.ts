// project-imports
import axios from 'utils/axios';

// types
import { Checker, CreateCheckerPayload, Event, EventCheckerAssignment, PagedResponse, UserStatus } from 'types/organizer';

// ==============================|| ORGANIZER API ||============================== //

export const getOrganizerEvents = async (page = 0, size = 10): Promise<PagedResponse<Event>> => {
  const response = await axios.get('/api/v1/events/organizer/events', {
    params: { page, size }
  });
  return response.data as PagedResponse<Event>;
};

export const requestPublishEvent = async (eventId: number) => {
  const response = await axios.post(`/api/v1/events/${eventId}/request-publish`);
  return response.data;
};

export const getOrganizerCheckers = async (): Promise<Checker[]> => {
  const response = await axios.get('/api/v1/organizer/checkers');
  return response.data as Checker[];
};

export const createOrganizerChecker = async (payload: CreateCheckerPayload): Promise<Checker> => {
  const response = await axios.post('/api/v1/organizer/checkers', payload);
  return response.data as Checker;
};

export const updateOrganizerCheckerStatus = async (id: number, status: UserStatus): Promise<Checker> => {
  const response = await axios.put(`/api/v1/organizer/checkers/${id}/status`, { status });
  return response.data as Checker;
};

export const getEventCheckers = async (eventId: number): Promise<EventCheckerAssignment[]> => {
  const response = await axios.get(`/api/v1/organizer/events/${eventId}/checkers`);
  return response.data as EventCheckerAssignment[];
};

export const assignEventChecker = async (eventId: number, checkerId: number): Promise<EventCheckerAssignment> => {
  const response = await axios.post(`/api/v1/organizer/events/${eventId}/checkers`, { checkerId });
  return response.data as EventCheckerAssignment;
};

export const removeEventChecker = async (eventId: number, checkerId: number): Promise<void> => {
  await axios.delete(`/api/v1/organizer/events/${eventId}/checkers/${checkerId}`);
};
