import { requestClient } from '#/api/request';

/**
 * 班级接口
 */

export interface ClassVO {
  id: string;
  schoolId: string;
  name: string;
  grade: string;
  classNumber?: string; // 班级编号
  headTeacherId?: string;
  academicYear?: string;
  status: string;
  statusDesc?: string; // 状态描述
  remark?: string; // 备注
  createdTime?: string; // 创建时间（完整时间戳）
  createdDate?: string; // 创建日期（年月日格式，前端显示用）
  updatedTime?: string; // 更新时间
  teacherCount?: number; // 教师人数
  studentCount?: number; // 学生人数
  headTeacherName?: string; // 班主任姓名
}

export interface TeacherClassInfo {
  teacherId: string;
  subjectId: string;
  grade: string;
  role: string; // head_teacher | subject_teacher
}

export interface AddTeacherToClassDTO {
  classId: string;
  teachers: TeacherClassInfo[];
}

export interface ClassTeacherVO {
  teacherId: string;
  teacherName: string;
  username: string;
  phone?: string;
  subjectId: string;
  subjectName: string;
  grade: string;
  role: string;
  relationId: string;
}

/**
 * 添加教师到班级
 */
export async function addTeachersToClassApi(data: AddTeacherToClassDTO) {
  return requestClient.post('/api/classes/add-teachers', data);
}

/**
 * 根据班级ID获取教师列表
 */
export async function getClassTeachersApi(classId: string) {
  return requestClient.get<ClassTeacherVO[]>('/api/classes/teachers', {
    params: { classId },
  });
}

/**
 * 分页查询我的班级列表
 */
export async function getMyClassListApi(params: {
  current: number;
  keyword?: string;
  size: number;
}) {
  return requestClient.get('/api/classes/my-list', { params });
}

/**
 * 根据ID获取班级详情
 */
export async function getClassByIdApi(id: string) {
  return requestClient.get<ClassVO>(`/api/classes/${id}`);
}

/**
 * 创建班级
 */
export async function createClassApi(data: Partial<ClassVO>) {
  return requestClient.post<ClassVO>('/api/classes', data);
}

/**
 * 更新班级
 */
export async function updateClassApi(id: string, data: Partial<ClassVO>) {
  return requestClient.put<ClassVO>(`/api/classes/${id}`, data);
}

/**
 * 删除班级
 */
export async function deleteClassApi(id: string) {
  return requestClient.delete(`/api/classes/${id}`);
}
