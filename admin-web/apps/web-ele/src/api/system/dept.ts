import { requestClient } from '#/api/request';

/**
 * 部门数据类型
 */
export interface Dept {
  id?: string;
  parentId?: string;
  deptCode: string;
  deptName: string;
  deptType?: string;
  leaderId?: string;
  leaderName?: string;
  phone?: string;
  email?: string;
  sortOrder?: number;
  status?: string;
  ancestors?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
  children?: Dept[];
}

/**
 * 部门 API
 */
export const deptApi = {
  /**
   * 获取部门树
   */
  async getDeptTree() {
    return requestClient.get<Dept[]>('/system/dept/tree');
  },

  /**
   * 获取部门列表
   */
  async getDeptList(params?: { deptName?: string; status?: string }) {
    return requestClient.get<Dept[]>('/system/dept/list', { params });
  },

  /**
   * 根据ID获取部门
   */
  async getDeptById(id: string) {
    return requestClient.get<Dept>(`/system/dept/${id}`);
  },

  /**
   * 创建部门
   */
  async createDept(data: Dept) {
    return requestClient.post<Dept>('/system/dept', data);
  },

  /**
   * 更新部门
   */
  async updateDept(id: string, data: Dept) {
    return requestClient.put<Dept>(`/system/dept/${id}`, data);
  },

  /**
   * 删除部门
   */
  async deleteDept(id: string) {
    return requestClient.delete(`/system/dept/${id}`);
  },
};

