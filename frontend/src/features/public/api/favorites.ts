import axios from 'utils/axios';
import { Event, PagedResponse } from 'types/organizer';

export const getMyFavorites = async (params: { page?: number; size?: number } = {}): Promise<PagedResponse<Event>> => {
  const response = await axios.get('/api/v1/users/me/favorites', { params });
  return response.data as PagedResponse<Event>;
};

export const addFavorite = async (eventId: number): Promise<void> => {
  await axios.post(`/api/v1/events/${eventId}/favorites`);
};

export const removeFavorite = async (eventId: number): Promise<void> => {
  await axios.delete(`/api/v1/events/${eventId}/favorites`);
};
