import { requestClient } from '#/api/request'

/**
 * 章节日历配置 API
 */

export interface ChapterScheduleVO {
  id: string
  chapterId: string
  chapterName?: string
  academicTermConfigId?: string
  grade: string
  subjectType: string
  semester: string
  edition?: string
  academicYear: string
  startDate: string
  endDate: string
  scheduleSource?: string
  remark?: string
  createdTime?: string
  createdBy?: string
  updatedTime?: string
  updatedBy?: string
}

export interface ChapterScheduleCalendarVO {
  termStartDate: string
  termEndDate: string
  schedules: ChapterScheduleVO[]
}

export interface ChapterScheduleQueryDTO {
  grade?: string
  subjectType?: string
  semester?: string
  edition?: string
  academicYear?: string
}

export interface ChapterScheduleCreateDTO {
  chapterId: string
  grade: string
  subjectType: string
  semester: string
  edition?: string
  academicYear: string
  startDate: string
  remark?: string
}

export interface ChapterScheduleUpdateDTO {
  startDate?: string
  remark?: string
}

export const chapterScheduleApi = {
  /**
   * 查询章节日历配置列表
   */
  getList(params: ChapterScheduleQueryDTO) {
    return requestClient.get<ChapterScheduleVO[]>('/api/chapter-schedule/list', { params })
  },

  /**
   * 获取日历视图数据
   */
  getCalendar(params: ChapterScheduleQueryDTO) {
    return requestClient.get<ChapterScheduleCalendarVO>('/api/chapter-schedule/calendar', { params })
  },

  /**
   * 创建章节日历配置
   */
  create(data: ChapterScheduleCreateDTO) {
    return requestClient.post<ChapterScheduleVO>('/api/chapter-schedule', data)
  },

  /**
   * 更新章节日历配置
   */
  update(id: string, data: ChapterScheduleUpdateDTO) {
    return requestClient.put<ChapterScheduleVO>(`/api/chapter-schedule/${id}`, data)
  },

  /**
   * 删除章节日历配置
   */
  delete(id: string) {
    return requestClient.delete(`/api/chapter-schedule/${id}`)
  }
}

