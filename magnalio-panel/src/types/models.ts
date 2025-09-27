export type UUID = string;

export interface Provider {
  id: UUID;
  companyName: string;
  contactName: string;
  email?: string;
  phone?: string;
  active: boolean;
}

export type PaymentStatus = 'CREATED' | 'PENDING_APPROVAL' | 'APPROVED' | 'REJECTED' | 'PAID' | 'CANCELLED';

export interface Payment {
  id: UUID;
  providerId: UUID;
  amount: number;
  status: PaymentStatus;
  createdAt: string;
  paidAt?: string;
  description: string;
  approvalId?: string;
  approvalAt?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
