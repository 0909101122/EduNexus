import { requestClient } from '#/api/request';

export type TermValue = '上学期' | '下学期';

export interface AcademicTermConfig {
  id?: string;
  academicYear: string;
  term: TermValue;
  subject: string;
  grade: string;
  textbookVersion: string;
  defaultStartDate: string;
  defaultEndDate: string;
  globalOffsetDays: number;
  isEnabled: boolean;
  remark?: string;
  createdBy?: string;
  createdTime?: string;
  updatedBy?: string;
  updatedTime?: string;
}

export interface AcademicTermConfigQuery {
  current: number;
  size: number;
  academicYear?: string;
  term?: TermValue;
  subject?: string;
  grade?: string;
  textbookVersion?: string;
  enabled?: boolean;
}

export interface AcademicTermConfigLog {
  id: number;
  configId: string;
  operationType: 'CREATE' | 'UPDATE' | 'ENABLE' | 'DISABLE';
  operatorId?: string;
  operatorName?: string;
  beforePayload?: string;
  afterPayload?: string;
  createdTime: string;
}

export interface PageResult<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

type AcademicTermConfigPayload = Omit<
  AcademicTermConfig,
  'id' | 'createdBy' | 'createdTime' | 'updatedBy' | 'updatedTime'
>;

export const academicTermConfigApi = {
  getPage(params: AcademicTermConfigQuery) {
    return requestClient.get<PageResult<AcademicTermConfig>>('/api/academic-term-config', { params });
  },

  getDetail(id: string) {
    return requestClient.get<AcademicTermConfig>(`/api/academic-term-config/${id}`);
  },

  create(data: AcademicTermConfigPayload) {
    return requestClient.post<AcademicTermConfig>('/api/academic-term-config', data);
  },

  update(id: string, data: AcademicTermConfigPayload) {
    return requestClient.put<AcademicTermConfig>(`/api/academic-term-config/${id}`, data);
  },

  updateStatus(id: string, enable: boolean) {
    return requestClient.request<void>(`/api/academic-term-config/${id}/status`, {
      method: 'PATCH',
      data: { enable },
    });
  },

  getLogs(id: string, limit = 20) {
    return requestClient.get<AcademicTermConfigLog[]>(`/api/academic-term-config/${id}/logs`, {
      params: { limit },
    });
  },
};

