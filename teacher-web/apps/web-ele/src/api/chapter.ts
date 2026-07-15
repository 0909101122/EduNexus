import { requestClient } from '#/api/request';

/**
 * 章节管理 API
 */

export interface ChapterVO {
  id: string;
  name: string;
  chapterName?: string;
  sectionName?: string;
  grade: string;
  subjectType: string;
  semester: string;
  edition?: string;
  chapterNumber?: string;
  sectionNumber?: string;
  overview?: string;
  sortOrder?: number;
  isEnabled?: boolean;
  knowledgePointCount?: number;
  knowledgePoints?: any[];
  createdTime?: string;
  updatedTime?: string;
  children?: ChapterVO[];
  startDate?: null | string;
  endDate?: null | string;
}

export interface ChapterCreateDTO {
  chapterName: string;
  grade: string;
  subjectType: string;
  semester: string;
  edition?: string;
  chapterNumber?: string;
  overview?: string;
  sortOrder?: number;
  isEnabled?: boolean;
  startDate?: null | string;
  endDate?: null | string;
}

export interface ChapterUpdateDTO extends ChapterCreateDTO {}

export interface SectionCreateDTO {
  sectionName: string;
  sectionNumber?: string;
  overview?: string;
  sortOrder?: number;
  isEnabled?: boolean;
  knowledgePointIds?: string[];
  startDate?: null | string;
  endDate?: null | string;
}

export interface SectionUpdateDTO {
  sectionName: string;
  parentId?: string;
  sectionNumber?: string;
  overview?: string;
  sortOrder?: number;
  isEnabled?: boolean;
  startDate?: null | string;
  endDate?: null | string;
}

/**
 * 查询章节列表
 */
export function getChapterList(params?: {
  edition?: string;
  grade?: string;
  keyword?: string;
  semester?: string;
  subjectType?: string;
}) {
  return requestClient.get<ChapterVO[]>('/api/chapter/list', { params });
}

/**
 * 获取章节详情
 */
export function getChapterById(id: string) {
  return requestClient.get<ChapterVO>(`/api/chapter/${id}`);
}

/**
 * 新增章节
 */
export function createChapter(data: ChapterCreateDTO) {
  return requestClient.post<string>('/api/chapter/chapters', data);
}

export function updateChapter(id: string, data: ChapterUpdateDTO) {
  return requestClient.put<void>(`/api/chapter/chapters/${id}`, data);
}

export function batchCreateSections(
  chapterId: string,
  sections: SectionCreateDTO[],
) {
  return requestClient.post<string[]>(
    `/api/chapter/chapters/${chapterId}/sections`,
    sections,
  );
}

export function updateSection(id: string, data: SectionUpdateDTO) {
  return requestClient.put<void>(`/api/chapter/sections/${id}`, data);
}

/**
 * 删除章节
 */
export function deleteChapter(id: string) {
  return requestClient.delete<void>(`/api/chapter/${id}`);
}

/**
 * 为章节添加知识点
 */
export function addKnowledgePointsToChapter(
  chapterId: string,
  knowledgePointIds: string[],
) {
  return requestClient.post<void>(
    `/api/chapter/${chapterId}/knowledge-points`,
    knowledgePointIds,
  );
}

/**
 * 从章节移除知识点
 */
export function removeKnowledgePointFromChapter(
  chapterId: string,
  knowledgePointId: string,
) {
  return requestClient.delete<void>(
    `/api/chapter/${chapterId}/knowledge-points/${knowledgePointId}`,
  );
}

/**
 * 查询章节可用的知识点列表
 */
export function getAvailableKnowledgePoints(chapterId: string) {
  return requestClient.get<any[]>(
    `/api/chapter/${chapterId}/available-knowledge-points`,
  );
}

/**
 * 根据知识点查询已关联的章节
 */
export function getChaptersByKnowledgePoint(knowledgePointId: string) {
  return requestClient.get<ChapterVO[]>(
    `/api/chapter/knowledge-point/${knowledgePointId}/chapters`,
  );
}
