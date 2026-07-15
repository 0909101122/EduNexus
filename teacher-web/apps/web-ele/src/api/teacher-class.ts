import { requestClient } from '#/api/request';

/**
 * 班级信息接口
 */
export interface TeacherClass {
  id: string;
  className: string;
  grade: string;
  classNumber: string;
  headTeacherName?: string;
  schoolYear?: string;
  description?: string;
  creatorId: string;
  creatorName?: string;
  studentCount: number;
  teacherCount: number;
  status: string;
  createdTime: string;
  updatedTime: string;
}

/**
 * 创建/更新班级DTO
 */
export interface TeacherClassDTO {
  id?: string;
  grade: string;
  classNumber: string;
  headTeacherName?: string;
  schoolYear?: string;
  description?: string;
}

/**
 * 分页查询参数
 */
export interface ClassListParams {
  current?: number;
  size?: number;
  keyword?: string;
}

/**
 * 分页结果
 */
export interface PageResult<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

/**
 * 获取我的班级列表
 */
export async function getMyClassListApi(params: ClassListParams) {
  return requestClient.get<PageResult<TeacherClass>>(
    '/api/teacher/class/my-list',
    {
      params,
    },
  );
}

/**
 * 获取班级详情
 */
export async function getClassByIdApi(id: string) {
  return requestClient.get<TeacherClass>(`/api/teacher/class/${id}`);
}

/**
 * 创建班级
 */
export async function createClassApi(data: TeacherClassDTO) {
  return requestClient.post<TeacherClass>('/api/teacher/class', data);
}

/**
 * 更新班级
 */
export async function updateClassApi(id: string, data: TeacherClassDTO) {
  return requestClient.put<TeacherClass>(`/api/teacher/class/${id}`, data);
}

/**
 * 删除班级
 */
export async function deleteClassApi(id: string) {
  return requestClient.delete(`/api/teacher/class/${id}`);
}
