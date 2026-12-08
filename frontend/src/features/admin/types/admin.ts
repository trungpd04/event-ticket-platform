// ==============================|| ADMIN - TYPES ||============================== //

export interface AdminEvent {
  id: number;
  title: string;
  description: string;
  location: string;
  startTime: string;
  endTime: string;
  status: 'PENDING' | 'PENDING_REVIEW' | 'PUBLISHED' | 'CLOSED';
  organizerId: number;
  feePolicyId?: number;
  thumbnailUrl?: string;
  bannerUrl?: string;
  category?: {
    id: number;
    name: string;
  };
  province?: {
    id: number;
    name: string;
  };
}

export interface AdminEventDetail extends AdminEvent {
  ticketSaleStartTime: string;
  ticketSaleEndTime: string;
  ticketTypes: AdminTicketType[];
}

export interface AdminTicketType {
  id: number;
  name: string;
  price: number;
  totalQuantity: number;
  minPerOrder: number;
  maxPerOrder: number;
}

export interface Category {
  id: number;
  name: string;
  slug?: string;
  iconUrl?: string;
  isActive: boolean;
}

export interface FeePolicy {
  id: number;
  name: string;
  organizerCommissionRate: number;
  customerFeeRate: number;
  customerFlatFee: number;
  isActive: boolean;
  isDefault: boolean;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export type EventStatus = 'PENDING' | 'PENDING_REVIEW' | 'PUBLISHED' | 'CLOSED';

export interface SearchAdminEventsParams {
  title?: string;
  status?: EventStatus;
  categoryId?: number;
  provinceId?: number;
  page?: number;
  size?: number;
}

export interface UpdateEventStatusPayload {
  status: EventStatus;
}

export interface UpdateEventFeePolicyPayload {
  feePolicyId: number;
}

export type UserStatus = 'ACTIVE' | 'BANNED';

export interface Checker {
  id: number;
  email: string;
  fullName: string;
  phone?: string;
  roles: string[];
  status: UserStatus;
}

export interface CreateCheckerPayload {
  email: string;
  password: string;
  fullName: string;
  phone?: string;
}

export interface EventCheckerAssignment {
  id: number;
  eventId: number;
  checkerId: number;
  checkerEmail: string;
  checkerFullName: string;
  createdAt: string;
}
