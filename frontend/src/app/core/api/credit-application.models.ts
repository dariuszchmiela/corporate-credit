export type ApplicationStatus = 'SUBMITTED' | 'APPROVED' | 'REJECTED';

export type CreditCurrency = 'PLN' | 'EUR';

export type Decision = 'APPROVE' | 'REJECT';

export type SortField = 'createdAt' | 'amount';

export type SortDirection = 'asc' | 'desc';

export interface CreditApplicationResponse {
  id: string;
  companyName: string;
  taxId: string;
  amount: number;
  currency: CreditCurrency;
  termMonths: number;
  status: ApplicationStatus;
  createdAt: string;
  decidedAt: string | null;
  decisionReason: string | null;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface FieldViolation {
  field: string;
  message: string;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  instance?: string;
  errors?: FieldViolation[];
}

export interface CreditApplicationListQuery {
  status?: ApplicationStatus;
  page: number;
  size: number;
  sortField: SortField;
  sortDirection: SortDirection;
}

export interface CreditApplicationRequest {
  companyName: string;
  taxId: string;
  amount: number;
  currency: CreditCurrency;
  termMonths: number;
}

export interface DecisionRequest {
  decision: Decision;
  reason: string | null;
}
