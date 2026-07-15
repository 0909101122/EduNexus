import { requestClient } from '#/api/request';

/**
 * 教师接口
 */

export interface SubjectVO {
  id: string;
  name: string;
  code: string;
  sortOrder: number;
}

export interface TeacherVO {
  id: string;
  schoolId: string;
  schoolName?: string;
  userId?: string;
  name: string;
  phone?: string;
  isHeadTeacher: boolean;
  status: string;
  subjects?: SubjectVO[];
  subjectIds?: string[];
  subjectNames?: string[];
}

/**
 * 根据学校ID获取教师列表
 */
export async function getTeachersBySchoolIdApi(schoolId: string) {
  return requestClient.get<TeacherVO[]>('/api/teachers/list', {
    params: { schoolId },
  });
}
