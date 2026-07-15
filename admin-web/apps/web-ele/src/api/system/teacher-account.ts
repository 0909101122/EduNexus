import { requestClient } from '#/api/request';

export interface TeacherAccount {
  id?: string;
  username: string;
  password?: string;
  displayName?: string;
  userType?: string;
  enabled?: number;
  createdTime?: string;
  updatedTime?: string;
}

export const teacherAccountApi = {
  async page(params: { current: number; size: number; username?: string }) {
    return requestClient.get('/api/admin/teacher-account/page', { params });
  },

  async create(data: TeacherAccount) {
    return requestClient.post('/api/admin/teacher-account', data);
  },

  async update(id: string, data: TeacherAccount) {
    return requestClient.put(`/api/admin/teacher-account/${id}`, data);
  },

  async remove(id: string) {
    return requestClient.delete(`/api/admin/teacher-account/${id}`);
  },

  async resetPassword(id: string, password: string) {
    return requestClient.post(`/api/admin/teacher-account/${id}/reset-password`, { password });
  },

  async toggle(id: string, enabled: number) {
    return requestClient.post(`/api/admin/teacher-account/${id}/toggle`, { enabled });
  },

  async getStats() {
    return requestClient.get('/api/admin/teacher-account/stats');
  },
};


