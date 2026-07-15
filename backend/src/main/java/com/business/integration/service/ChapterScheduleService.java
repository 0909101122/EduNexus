package com.business.integration.service;

import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.ChapterScheduleCreateDTO;
import com.business.integration.dto.ChapterScheduleQueryDTO;
import com.business.integration.dto.ChapterScheduleUpdateDTO;
import com.business.integration.entity.AcademicTermConfig;
import com.business.integration.entity.Chapter;
import com.business.integration.entity.ChapterSchedule;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.mapper.ChapterScheduleMapper;
import com.business.integration.vo.ChapterScheduleCalendarVO;
import com.business.integration.vo.ChapterScheduleVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 章节日历配置服务
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Service
@Slf4j
public class ChapterScheduleService {

    @Autowired
    private ChapterScheduleMapper scheduleMapper;

    @Autowired
    private ChapterMapper chapterMapper;

    @Autowired
    private AcademicTermConfigService academicTermConfigService;

    /**
     * 学期字段映射：上册 ↔ 上学期，下册 ↔ 下学期
     */
    private static final String SEMESTER_UPPER = "上册";
    private static final String SEMESTER_LOWER = "下册";
    private static final String TERM_UPPER = "上学期";
    private static final String TERM_LOWER = "下学期";

    /**
     * 将章节学期（上册/下册）转换为学期日程学期（上学期/下学期）
     */
    private String convertSemesterToTerm(String semester) {
        if (SEMESTER_UPPER.equals(semester)) {
            return TERM_UPPER;
        } else if (SEMESTER_LOWER.equals(semester)) {
            return TERM_LOWER;
        }
        throw new BusinessException("不支持的学期值: " + semester + "，应为：上册 或 下册");
    }

    /**
     * 查询章节日历配置列表
     */
    public List<ChapterScheduleVO> getList(ChapterScheduleQueryDTO queryDTO) {
        List<ChapterSchedule> list = scheduleMapper.selectByParams(
                queryDTO.getGrade(),
                queryDTO.getSubjectType(),
                queryDTO.getSemester(),
                queryDTO.getEdition(),
                queryDTO.getAcademicYear()
        );

        return list.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取日历视图数据（包含学期日程和章节配置）
     */
    public ChapterScheduleCalendarVO getCalendar(ChapterScheduleQueryDTO queryDTO) {
        // 1. 获取学期日程配置
        String term = convertSemesterToTerm(queryDTO.getSemester());
        AcademicTermConfig termConfig = academicTermConfigService.getActiveConfig(
                queryDTO.getAcademicYear(),
                term,
                queryDTO.getSubjectType(),
                queryDTO.getGrade(),
                queryDTO.getEdition()
        );

        if (termConfig == null) {
            throw new BusinessException("未找到对应的学期日程配置，请先在" +
                    "教学配置 > 学期日程" + "中配置该年级、学科、学期、教材版本的学期日程");
        }

        // 2. 查询章节配置列表
        List<ChapterScheduleVO> schedules = getList(queryDTO);

        // 3. 构建日历视图
        ChapterScheduleCalendarVO calendarVO = new ChapterScheduleCalendarVO();
        calendarVO.setTermStartDate(termConfig.getDefaultStartDate());
        calendarVO.setTermEndDate(termConfig.getDefaultEndDate());
        calendarVO.setSchedules(schedules);

        return calendarVO;
    }

    /**
     * 创建章节日历配置
     */
    @Transactional(rollbackFor = Exception.class)
    public ChapterScheduleVO create(ChapterScheduleCreateDTO dto) {
        // 1. 验证章节是否存在
        Chapter chapter = chapterMapper.selectById(dto.getChapterId());
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }

        // 2. 验证章节的年级、学科、学期、教材版本是否匹配
        validateChapterMatch(dto, chapter);

        // 3. 获取学期日程配置，用于计算结束日期
        String term = convertSemesterToTerm(dto.getSemester());
        AcademicTermConfig termConfig = academicTermConfigService.getActiveConfig(
                dto.getAcademicYear(),
                term,
                dto.getSubjectType(),
                dto.getGrade(),
                dto.getEdition()
        );

        if (termConfig == null) {
            throw new BusinessException("未找到对应的学期日程配置，请先在" +
                    "教学配置 > 学期日程" + "中配置该年级、学科、学期、教材版本的学期日程");
        }

        // 4. 计算结束日期（统一使用学期结束日）
        LocalDate endDate = termConfig.getDefaultEndDate();

        // 5. 检查日期冲突
        checkConflict(dto.getGrade(), dto.getSubjectType(), dto.getSemester(),
                dto.getEdition(), dto.getAcademicYear(), dto.getStartDate(), endDate, null);

        // 6. 检查是否已存在配置
        ChapterSchedule existing = scheduleMapper.selectByChapterId(dto.getChapterId(), dto.getAcademicYear());
        if (existing != null) {
            throw new BusinessException("该章节在本学年已存在配置，请使用更新接口");
        }

        // 7. 创建配置
        ChapterSchedule schedule = new ChapterSchedule();
        BeanUtils.copyProperties(dto, schedule);
        schedule.setEndDate(endDate);
        schedule.setAcademicTermConfigId(termConfig.getId());
        schedule.setScheduleSource("手动配置");
        schedule.setCreatedTime(LocalDateTime.now());
        schedule.setUpdatedTime(LocalDateTime.now());

        scheduleMapper.insert(schedule);
        
        // 8. 同步更新 chapter 表的日期字段
        chapter.setStartDate(schedule.getStartDate());
        chapter.setEndDate(schedule.getEndDate());
        chapter.setUpdatedTime(LocalDateTime.now());
        chapterMapper.updateById(chapter);
        
        log.info("创建章节日历配置成功: id={}, chapterId={}, startDate={}, endDate={}",
                schedule.getId(), schedule.getChapterId(), schedule.getStartDate(), schedule.getEndDate());

        return convertToVO(schedule);
    }

    /**
     * 更新章节日历配置
     */
    @Transactional(rollbackFor = Exception.class)
    public ChapterScheduleVO update(String id, ChapterScheduleUpdateDTO dto) {
        ChapterSchedule existing = scheduleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("章节日历配置不存在");
        }

        // 如果更新了开始日期，需要重新计算结束日期
        LocalDate startDate = dto.getStartDate() != null ? dto.getStartDate() : existing.getStartDate();
        LocalDate endDate = existing.getEndDate();

        if (dto.getStartDate() != null && !dto.getStartDate().equals(existing.getStartDate())) {
            // 获取学期日程配置，重新计算结束日期
            String term = convertSemesterToTerm(existing.getSemester());
            AcademicTermConfig termConfig = academicTermConfigService.getActiveConfig(
                    existing.getAcademicYear(),
                    term,
                    existing.getSubjectType(),
                    existing.getGrade(),
                    existing.getEdition()
            );

            if (termConfig != null) {
                endDate = termConfig.getDefaultEndDate();
            }

            // 检查日期冲突
            checkConflict(existing.getGrade(), existing.getSubjectType(), existing.getSemester(),
                    existing.getEdition(), existing.getAcademicYear(), startDate, endDate, id);
        }

        // 更新字段
        if (dto.getStartDate() != null) {
            existing.setStartDate(dto.getStartDate());
        }
        existing.setEndDate(endDate);
        if (dto.getRemark() != null) {
            existing.setRemark(dto.getRemark());
        }
        existing.setUpdatedTime(LocalDateTime.now());

        scheduleMapper.updateById(existing);
        
        // 同步更新 chapter 表的日期字段
        Chapter chapter = chapterMapper.selectById(existing.getChapterId());
        if (chapter != null) {
            chapter.setStartDate(existing.getStartDate());
            chapter.setEndDate(existing.getEndDate());
            chapter.setUpdatedTime(LocalDateTime.now());
            chapterMapper.updateById(chapter);
        }
        
        log.info("更新章节日历配置成功: id={}, startDate={}, endDate={}",
                id, existing.getStartDate(), existing.getEndDate());

        return convertToVO(existing);
    }

    /**
     * 删除章节日历配置
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String id) {
        ChapterSchedule existing = scheduleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("章节日历配置不存在");
        }

        scheduleMapper.deleteById(id);
        
        // 同步清空 chapter 表的日期字段
        chapterMapper.update(
                null,
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Chapter>()
                        .set(Chapter::getStartDate, null)
                        .set(Chapter::getEndDate, null)
                        .set(Chapter::getUpdatedTime, LocalDateTime.now())
                        .eq(Chapter::getId, existing.getChapterId())
        );
        
        log.info("删除章节日历配置成功: id={}", id);
    }

    /**
     * 验证章节的年级、学科、学期、教材版本是否匹配
     */
    private void validateChapterMatch(ChapterScheduleCreateDTO dto, Chapter chapter) {
        if (!dto.getGrade().equals(chapter.getGrade())) {
            throw new BusinessException("章节的年级与配置不匹配");
        }
        if (!dto.getSubjectType().equals(chapter.getSubjectType())) {
            throw new BusinessException("章节的学科类型与配置不匹配");
        }
        if (!dto.getSemester().equals(chapter.getSemester())) {
            throw new BusinessException("章节的学期与配置不匹配");
        }
        if (dto.getEdition() != null && !dto.getEdition().equals(chapter.getEdition())) {
            throw new BusinessException("章节的教材版本与配置不匹配");
        }
    }

    /**
     * 检查日期冲突：同一天不能有多个章节配置
     */
    private void checkConflict(String grade, String subjectType, String semester,
                                String edition, String academicYear,
                                LocalDate startDate, LocalDate endDate, String excludeId) {
        List<ChapterSchedule> conflicts = scheduleMapper.findConflicts(
                grade, subjectType, semester, edition, academicYear,
                startDate, excludeId
        );

        if (!conflicts.isEmpty()) {
            StringBuilder conflictInfo = new StringBuilder("日期冲突：");
            for (ChapterSchedule conflict : conflicts) {
                Chapter conflictChapter = chapterMapper.selectById(conflict.getChapterId());
                String chapterName = conflictChapter != null ? conflictChapter.getName() : "未知章节";
                conflictInfo.append(String.format("\n- %s (开始日期：%s)",
                        chapterName, conflict.getStartDate()));
            }
            throw new BusinessException(conflictInfo.toString() + "\n\n同一天不能配置多个章节，请选择其他日期。");
        }
    }

    /**
     * 转换为 VO
     */
    private ChapterScheduleVO convertToVO(ChapterSchedule schedule) {
        ChapterScheduleVO vo = new ChapterScheduleVO();
        BeanUtils.copyProperties(schedule, vo);

        // 查询章节名称
        Chapter chapter = chapterMapper.selectById(schedule.getChapterId());
        if (chapter != null) {
            vo.setChapterName(chapter.getName());
        }

        return vo;
    }
}

