import { ParamMap } from '@angular/router';

import {
  ApplicationStatus,
  CreditApplicationListQuery,
  SortDirection,
  SortField,
} from '../../core/api/credit-application.models';

export const DEFAULT_PAGE = 0;
export const DEFAULT_SIZE = 20;
export const DEFAULT_SORT_FIELD: SortField = 'createdAt';
export const DEFAULT_SORT_DIRECTION: SortDirection = 'desc';

export const STATUSES: ApplicationStatus[] = ['SUBMITTED', 'APPROVED', 'REJECTED'];
const SORT_FIELDS: SortField[] = ['createdAt', 'amount'];
const SORT_DIRECTIONS: SortDirection[] = ['asc', 'desc'];

export function queryFromParams(params: ParamMap): CreditApplicationListQuery {
  const [field, direction] = (params.get('sort') ?? '').split(',');
  return {
    status: STATUSES.find((status) => status === params.get('status')),
    page: positiveInt(params.get('page'), DEFAULT_PAGE, 0),
    size: positiveInt(params.get('size'), DEFAULT_SIZE, 1),
    sortField: SORT_FIELDS.find((candidate) => candidate === field) ?? DEFAULT_SORT_FIELD,
    sortDirection: SORT_DIRECTIONS.find((candidate) => candidate === direction) ?? DEFAULT_SORT_DIRECTION,
  };
}

function positiveInt(value: string | null, fallback: number, min: number): number {
  const parsed = Number.parseInt(value ?? '', 10);
  return Number.isNaN(parsed) || parsed < min ? fallback : parsed;
}
