package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.dailypractice.DailyPracticeCalendarQueryDTO;
import com.business.integration.dto.dailypractice.DailyPracticeChapterScopeDTO;
import com.business.integration.dto.dailypractice.DailyPracticeMakeupDTO;
import com.business.integration.dto.dailypractice.DailyPracticeQuestionDTO;
import com.business.integration.dto.dailypractice.DailyPracticeSubmitDTO;
import com.business.integration.dto.dailypractice.DailyPracticeTaskByDateQueryDTO;
import com.business.integration.dto.dailypractice.DailyPracticeTaskCreateDTO;
import com.business.integration.entity.Chapter;
import com.business.integration.entity.DailyPracticeMakeup;
import com.business.integration.entity.DailyPracticeRecord;
import com.business.integration.entity.DailyPracticeTask;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.enums.DailyPracticeMakeupStatus;
import com.business.integration.enums.DailyPracticeTaskStatus;
import com.business.integration.mapper.ChapterKnowledgePointMapper;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.mapper.DailyPracticeMakeupMapper;
import com.business.integration.mapper.DailyPracticeRecordMapper;
import com.business.integration.mapper.DailyPracticeTaskMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.vo.DailyPracticeCalendarDayVO;
import com.business.integration.vo.DailyPracticeCalendarVO;
import com.business.integration.vo.DailyPracticeChapterScopeVO;
import com.business.integration.vo.DailyPracticeMakeupVO;
import com.business.integration.vo.DailyPracticeQuestionVO;
import com.business.integration.vo.DailyPracticeTaskVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 每日一练服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyPracticeService {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .build();

    private final DailyPracticeTaskMapper taskMapper;
    private final DailyPracticeRecordMapper recordMapper;
    private final DailyPracticeMakeupMapper makeupMapper;
    private final ChapterMapper chapterMapper;
    private final ChapterKnowledgePointMapper chapterKnowledgePointMapper;
    private final QuestionMapper questionMapper;
    private final QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;
    private final StudentAnswerRecordMapper studentAnswerRecordMapper;

    /**
     * 手动创建任务
     */
    @Transactional(rollbackFor = Exception.class)
    public DailyPracticeTaskVO createManualTask(DailyPracticeTaskCreateDTO dto) {
        ensureUniqueTask(dto.getStudentId(), dto.getSubject(), dto.getTaskDate());

        DailyPracticeTask task = new DailyPracticeTask();
        BeanUtils.copyProperties(dto, task);
        task.setStatus(Boolean.TRUE.equals(dto.getMakeupTask())
                ? DailyPracticeTaskStatus.MAKEUP_PENDING.name()
                : DailyPracticeTaskStatus.PENDING.name());
        task.setHasLevel5(hasLevel5Question(dto.getQuestions()));
        task.setMakeupAllowed(Boolean.TRUE.equals(dto.getMakeupAllowed()));
        task.setIsMakeup(Boolean.TRUE.equals(dto.getMakeupTask()));
        task.setQuestionSnapshot(toJsonNode(dto.getQuestions()));
        task.setChapterScope(toJsonNode(dto.getChapterScope()));
        taskMapper.insert(task);
        // 在返回前记录快照与 VO 大小，便于排查前端收到空题单的问题
        try {
            // 如果当前 task 的 snapshot 为空，短重试从 DB 重新读取（处理并发/时序问题）
            if (task != null && (task.getQuestionSnapshot() == null || task.getQuestionSnapshot().isEmpty())) {
                log.warn("发现 task.questionSnapshot 为空，尝试短重试重新加载 task: taskId={}", task.getId());
                for (int i = 0; i < 3; i++) {
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    DailyPracticeTask refreshed = taskMapper.selectById(task.getId());
                    if (refreshed != null && refreshed.getQuestionSnapshot() != null && refreshed.getQuestionSnapshot().isArray()
                            && refreshed.getQuestionSnapshot().size() > 0) {
                        task = refreshed;
                        log.info("短重试命中：重新读取到非空 snapshot，taskId={}, snapshotSize={}", task.getId(), task.getQuestionSnapshot().size());
                        break;
                    } else {
                          // 尝试使用原始 SQL 获取 question_snapshot 文本并强制解析，绕过可能的 TypeHandler 问题
                        try {
                            String raw = taskMapper.selectQuestionSnapshotById(task.getId());
                            if (raw != null && !raw.isBlank()) {
                                JsonNode node = OBJECT_MAPPER.readTree(raw);
                                if (node != null && node.isArray() && node.size() > 0) {
                                    task.setQuestionSnapshot(node);
                                    log.info("短重试通过原始 SQL 成功解析 snapshot，taskId={}, snapshotSize={}", task.getId(), node.size());
                                    break;
                                }
                            }
                        } catch (Exception ex) {
                            log.debug("短重试通过原始 SQL 解析 snapshot 失败: taskId={}, err={}", task.getId(), ex.getMessage());
                        }
                        log.debug("短重试未命中（{} 次）：taskId={}", i + 1, task.getId());
                    }
                }
            }

            int snapshotSize = 0;
            if (task.getQuestionSnapshot() != null && task.getQuestionSnapshot().isArray()) {
                snapshotSize = task.getQuestionSnapshot().size();
            }
            log.info("准备返回任务给前端: taskId={}, questionSnapshot.size={}", task.getId(), snapshotSize);
            DailyPracticeTaskVO vo = convertToTaskVO(task);
            log.info("返回 VO 包含 questions.size={}", vo.getQuestions() == null ? 0 : vo.getQuestions().size());
            try {
                String voJson = OBJECT_MAPPER.writeValueAsString(vo);
                log.debug("返回 VO JSON: {}", voJson);
            } catch (Exception ignore) {
            }
            return vo;
        } catch (Exception ex) {
            log.error("构建返回 VO 时出错，taskId={}", task == null ? null : task.getId(), ex);
            throw ex;
        }
    }

    /**
     * 查询日历
     */
    public DailyPracticeCalendarVO getCalendar(DailyPracticeCalendarQueryDTO queryDTO) {
        YearMonth yearMonth = YearMonth.parse(queryDTO.getMonth());
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        LambdaQueryWrapper<DailyPracticeTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DailyPracticeTask::getStudentId, queryDTO.getStudentId())
                .eq(DailyPracticeTask::getSubject, queryDTO.getSubject())
                .between(DailyPracticeTask::getTaskDate, start, end);
        Optional.ofNullable(queryDTO.getGrade()).filter(s -> !s.isBlank())
                .ifPresent(grade -> wrapper.eq(DailyPracticeTask::getGrade, grade));
        Optional.ofNullable(queryDTO.getTerm()).filter(s -> !s.isBlank())
                .ifPresent(term -> wrapper.eq(DailyPracticeTask::getTerm, normalizeTerm(term)));
        Optional.ofNullable(queryDTO.getTextbookVersion()).filter(s -> !s.isBlank())
                .ifPresent(version -> wrapper.eq(DailyPracticeTask::getTextbookVersion, version));

        List<DailyPracticeTask> tasks = taskMapper.selectList(wrapper);
        Map<LocalDate, List<DailyPracticeTask>> grouped = tasks.stream()
                .collect(Collectors.groupingBy(DailyPracticeTask::getTaskDate));

        List<DailyPracticeCalendarDayVO> days = new ArrayList<>();
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            DailyPracticeCalendarDayVO dayVO = new DailyPracticeCalendarDayVO();
            dayVO.setDate(cursor);

            List<DailyPracticeTask> dayTasks = grouped.getOrDefault(cursor, Collections.emptyList());
            DailyPracticeTask primary = dayTasks.stream()
                    .sorted((a, b) -> a.getUpdatedTime() == null ? 1 : b.getUpdatedTime() == null ? -1 :
                            b.getUpdatedTime().compareTo(a.getUpdatedTime()))
                    .findFirst()
                    .orElse(null);
            if (primary != null) {
                dayVO.setStatus(primary.getStatus());
                dayVO.setStatusLabel(statusLabel(primary.getStatus()));
                dayVO.setHasSubmission(isDoneStatus(primary.getStatus()));
                dayVO.setMakeupAllowed(Boolean.TRUE.equals(primary.getMakeupAllowed()));
                dayVO.setMakeupTask(Boolean.TRUE.equals(primary.getIsMakeup()));
            } else {
                dayVO.setStatus(DailyPracticeTaskStatus.PENDING.name());
                dayVO.setStatusLabel(DailyPracticeTaskStatus.PENDING.getLabel());
                dayVO.setHasSubmission(false);
                dayVO.setMakeupAllowed(false);
                dayVO.setMakeupTask(false);
            }
            days.add(dayVO);
            cursor = cursor.plusDays(1);
        }

        DailyPracticeCalendarVO vo = new DailyPracticeCalendarVO();
        vo.setMonth(queryDTO.getMonth());
        vo.setDays(days);
        return vo;
    }

    /**
     * 根据ID获取任务
     */
    public DailyPracticeTaskVO getTaskDetail(String taskId) {
        DailyPracticeTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }
        return convertToTaskVO(task);
    }

    /**
     * 根据日期获取任务（如果不存在，自动生成）
     */
    @Transactional(rollbackFor = Exception.class)
    public DailyPracticeTaskVO getTaskByDate(DailyPracticeTaskByDateQueryDTO dto) {
        // 添加调试日志
        log.info("getTaskByDate 请求参数: studentId={}, subject={}, date={}, grade={}, term={}, textbookVersion={}",
                dto.getStudentId(), dto.getSubject(), dto.getDate(), dto.getGrade(), dto.getTerm(), dto.getTextbookVersion());

        LambdaQueryWrapper<DailyPracticeTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DailyPracticeTask::getStudentId, dto.getStudentId())
                .eq(DailyPracticeTask::getSubject, dto.getSubject())
                .eq(DailyPracticeTask::getTaskDate, dto.getDate());
        Optional.ofNullable(dto.getGrade()).filter(s -> !s.isBlank())
                .ifPresent(grade -> wrapper.eq(DailyPracticeTask::getGrade, grade));
        // term 在表里使用"上学期/下学期"，这里查询时也做一次归一化，避免已生成任务查不出来导致重复插入
        Optional.ofNullable(dto.getTerm()).filter(s -> !s.isBlank())
                .ifPresent(term -> wrapper.eq(DailyPracticeTask::getTerm, normalizeTerm(term)));
        // 直接匹配文字版本（数据库已迁移，无需兼容旧代码）
        Optional.ofNullable(dto.getTextbookVersion()).filter(s -> !s.isBlank())
                .ifPresent(version -> wrapper.eq(DailyPracticeTask::getTextbookVersion, version));
        DailyPracticeTask task = taskMapper.selectOne(wrapper);
        
        // 如果任务不存在，自动生成；如果存在但题单为空且为待开始状态，**更新该任务的题单（不删除）**
        if (task == null) {
            log.info("任务不存在，自动生成每日一练任务: studentId={}, subject={}, date={}", 
                    dto.getStudentId(), dto.getSubject(), dto.getDate());
            task = generateTaskAuto(dto, null);
        } else {
            // 兼容历史数据：已存在任务但题单为空时，更新旧任务，避免删除带来的历史冗余
            boolean snapshotEmpty = task.getQuestionSnapshot() == null || task.getQuestionSnapshot().isEmpty();
            if (snapshotEmpty && DailyPracticeTaskStatus.PENDING.name().equals(task.getStatus())) {
                log.warn("检测到每日一练任务题单为空，更新旧任务题单: existingTaskId={}, studentId={}, subject={}, date={}",
                        task.getId(), dto.getStudentId(), dto.getSubject(), dto.getDate());
                // 生成题目并更新现有任务
                task = generateTaskAuto(dto, task.getId());
            }
        }
        
        // 在返回前记录快照与 VO 大小，便于排查前端收到空题单的问题
        try {
            int snapshotSize = 0;
            if (task.getQuestionSnapshot() != null && task.getQuestionSnapshot().isArray()) {
                snapshotSize = task.getQuestionSnapshot().size();
            }
            log.info("准备返回任务给前端: taskId={}, questionSnapshot.size={}", task.getId(), snapshotSize);
            DailyPracticeTaskVO vo = convertToTaskVO(task);
            log.info("返回 VO 包含 questions.size={}", vo.getQuestions() == null ? 0 : vo.getQuestions().size());
            try {
                String voJson = OBJECT_MAPPER.writeValueAsString(vo);
                log.debug("返回 VO JSON: {}", voJson);
            } catch (Exception ignore) {
            }
            return vo;
        } catch (Exception ex) {
            log.error("构建返回 VO 时出错，taskId={}", task == null ? null : task.getId(), ex);
            throw ex;
        }
    }
    
    /**
     * 自动生成每日一练任务
     */
    private DailyPracticeTask generateTaskAuto(DailyPracticeTaskByDateQueryDTO dto, String existingTaskId) {
        // 1. 参数校验
        if (dto.getGrade() == null || dto.getGrade().isBlank()) {
            throw new BusinessException("年级不能为空，无法自动生成任务");
        }
        if (dto.getTerm() == null || dto.getTerm().isBlank()) {
            throw new BusinessException("学期不能为空，无法自动生成任务");
        }
        if (dto.getTextbookVersion() == null || dto.getTextbookVersion().isBlank()) {
            throw new BusinessException("教材版本不能为空，无法自动生成任务");
        }
        
        // 2. 学期格式归一化（与 chapter 表的 semester 字段保持一致，例如 '上学期'/'下学期'）
        String semester = normalizeTerm(dto.getTerm());
        // 直接使用文字版本（数据库已迁移，无需归一化）
        String normalizedEdition = dto.getTextbookVersion();
        log.info("使用参数: grade={}, subject={}, semester={}, textbookVersion={}",
                dto.getGrade(), dto.getSubject(), semester, normalizedEdition);
        
        // 3. 查询符合条件的章节（当前日期 >= startDate）
        Map<String, Object> chapterParams = new java.util.HashMap<>();
        chapterParams.put("grade", dto.getGrade());
        chapterParams.put("subjectType", dto.getSubject());
        // ⚠️ 重要：chapter表的semester字段存储的是"上册"格式，需要转换
        chapterParams.put("semester", convertNormalizedTermToQuestionSemester(semester));
        chapterParams.put("edition", normalizedEdition);
        log.info("章节查询参数: {}", chapterParams);
        
        List<Chapter> primaryChapters = chapterMapper.selectByParams(chapterParams);
        log.info("按学期查询到 {} 个章节", primaryChapters != null ? primaryChapters.size() : 0);
        
        List<Chapter> fallbackChapters = null;
        if (primaryChapters == null || primaryChapters.isEmpty()) {
            log.warn("按学期筛选章节未命中，尝试放宽学期条件：grade={}, subject={}, semester={}, edition={}",
                    dto.getGrade(), dto.getSubject(), semester, dto.getTextbookVersion());
            chapterParams.remove("semester");
            fallbackChapters = chapterMapper.selectByParams(chapterParams);
            log.info("放宽学期条件后查询到 {} 个章节", fallbackChapters != null ? fallbackChapters.size() : 0);
        }
        List<Chapter> allChapters = (primaryChapters == null || primaryChapters.isEmpty())
                ? (fallbackChapters == null ? Collections.emptyList() : fallbackChapters)
                : primaryChapters;
        log.info("最终可用章节总数: {}", allChapters.size());
        LocalDate taskDate = dto.getDate();
        log.info("任务日期: {}, 将筛选 start_date <= 此日期的章节", taskDate);
        
        // 筛选可出题的章节（包括章和节）
        List<Chapter> availableChapters = allChapters.stream()
                .filter(ch -> {
                    LocalDate chapterStartDate = ch.getStartDate();
                    if (chapterStartDate == null) {
                        // 如果节的 startDate 为空，继承所属章的 startDate
                        if (ch.getParentId() != null) {
                            Chapter parent = allChapters.stream()
                                    .filter(p -> p.getId().equals(ch.getParentId()))
                                    .findFirst()
                                    .orElse(null);
                            if (parent != null) {
                                chapterStartDate = parent.getStartDate();
                            }
                        }
                    }
                    // 当前日期 >= 章节开始日期，可以出题
                    return chapterStartDate != null && !taskDate.isBefore(chapterStartDate);
                })
                .filter(ch -> ch.getIsEnabled() == null || ch.getIsEnabled())
                .collect(Collectors.toList());
        
        if (availableChapters.isEmpty()) {
            throw new BusinessException(String.format("日期 %s 没有可出题的章节（请检查章节的学习日期配置）", taskDate));
        }
        
        // 4. 获取章节ID列表，通过章节→知识点→题型→题目链路查询
        List<String> chapterIds = availableChapters.stream()
                .map(Chapter::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        
        if (chapterIds.isEmpty()) {
            throw new BusinessException("没有找到可用的章节，无法生成题目");
        }
        
        // 5. 查询学生最近N天已做题目（用于去重）
        List<String> excludeQuestionIds = getRecentAnsweredQuestionIds(dto.getStudentId(), dto.getSubject(), 14);
        
        // 6. 随机抽取题目（10题，至少1道难度5）
        // ⭐ 新链路：章节 → 知识点 → 题型 → 题目（纯 PG）
        // ⚠️ 重要：题目查询时使用章节表的实际学期值，而不是归一化值
        // 因为章节查询放宽了条件，找到的章节可能是"上册"，但归一化值是"上学期"
        Set<String> actualSemesters = availableChapters.stream()
                .map(Chapter::getSemester)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        log.info("章节实际学期值: {}", actualSemesters);

        List<Question> questions = selectRandomQuestionsByChapters(
                dto.getGrade(), dto.getSubject(), actualSemesters, normalizedEdition, chapterIds, excludeQuestionIds, 10);
        
        if (questions.size() < 10) {
            log.warn("自动生成任务时题目不足: 需要10题，实际{}题，studentId={}, date={}", 
                    questions.size(), dto.getStudentId(), taskDate);
        }
        
        // 7. 构建章节范围信息（只保存章，不保存节）
        List<DailyPracticeChapterScopeDTO> chapterScope = availableChapters.stream()
                .filter(ch -> ch.getParentId() == null) // 只取章
                .map(ch -> {
                    DailyPracticeChapterScopeDTO scope = new DailyPracticeChapterScopeDTO();
                    scope.setChapterId(ch.getId());
                    scope.setChapterName(ch.getName() != null ? ch.getName() : ch.getChapterName());
                    return scope;
                })
                .distinct()
                .collect(Collectors.toList());
        
        // 8. 转换为题目DTO（只保存必要信息）
        List<DailyPracticeQuestionDTO> questionDTOs = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            DailyPracticeQuestionDTO qDto = new DailyPracticeQuestionDTO();
            qDto.setQuestionId(q.getId());
            qDto.setSequence(i + 1);
            qDto.setDifficultyLevel(q.getDifficultyLevel());
            // 尝试从题目中获取章节信息
            if (q.getChapter() != null) {
                // 根据章节名称查找对应的章节ID
                Optional<Chapter> matchedChapter = availableChapters.stream()
                        .filter(ch -> ch.getName() != null && ch.getName().contains(q.getChapter()))
                        .findFirst();
                if (matchedChapter.isPresent()) {
                    Chapter ch = matchedChapter.get();
                    if (ch.getParentId() == null) {
                        qDto.setChapterId(ch.getId());
                    } else {
                        qDto.setSectionId(ch.getId());
                        qDto.setChapterId(ch.getParentId());
                    }
                }
            }
            questionDTOs.add(qDto);
        }
        
        // 9. 创建或更新任务
        DailyPracticeTask task = new DailyPracticeTask();
        task.setStudentId(dto.getStudentId());
        task.setSubject(dto.getSubject());
        task.setGrade(dto.getGrade());
        // term 字段持久化使用"上学期/下学期"语义，避免违反 chk_dpt_term 约束；
        // 前端传入可能是"上册/下册"，这里统一归一化。
        task.setTerm(normalizeTerm(dto.getTerm()));
        // textbookVersion 也需要归一化，确保与查询条件一致
                        task.setTextbookVersion(dto.getTextbookVersion());
        task.setTaskDate(taskDate);
        task.setStatus(DailyPracticeTaskStatus.PENDING.name());
        task.setHasLevel5(hasLevel5Question(questionDTOs));
        task.setMakeupAllowed(false);
        task.setIsMakeup(false);
        task.setQuestionSnapshot(toJsonNode(questionDTOs));
        task.setChapterScope(toJsonNode(chapterScope));
        task.setUpdatedTime(LocalDateTime.now());
        
        if (existingTaskId != null && !existingTaskId.isBlank()) {
            // 更新已有任务（保留原 createdTime）
            task.setId(existingTaskId);
            taskMapper.updateById(task);
            log.info("更新每日一练任务成功: taskId={}, studentId={}, date={}, questionCount={}",
                task.getId(), dto.getStudentId(), taskDate, questions.size());
            // 立即查询已有任务；若查询到的快照为空（在某些并发/序列化场景下可能发生），
            // 则返回内存中刚构建的 task，保证对外返回的一致性（避免前端收到空题单）。
            DailyPracticeTask existing = taskMapper.selectById(existingTaskId);
            int existingSnapshotSize = 0;
            if (existing != null && existing.getQuestionSnapshot() != null && existing.getQuestionSnapshot().isArray()) {
                existingSnapshotSize = existing.getQuestionSnapshot().size();
            }
            log.info("更新后查询到的快照大小: {}", existingSnapshotSize);
            if (existing == null || existingSnapshotSize == 0) {
                log.warn("更新后读取到的任务快照为空，返回内存中的构建任务以保证返回一致性: taskId={}", existingTaskId);
                // 保留原有 createdTime（如果查询到）以便追踪
                if (existing != null && existing.getCreatedTime() != null) {
                    task.setCreatedTime(existing.getCreatedTime());
                }
        return task;
    }
            return existing;
        } else {
            // 使用原子 upsert 插入或更新任务，避免并发重复创建
            task.setCreatedTime(LocalDateTime.now());
            try {
                DailyPracticeTask finalTask = taskMapper.upsertTask(task);
                log.info("自动生成/Upsert 每日一练任务成功: taskId={}, studentId={}, date={}, questionCount={}",
                        finalTask == null ? task.getId() : finalTask.getId(), dto.getStudentId(), taskDate,
                        questions.size());
                return finalTask == null ? task : finalTask;
            } catch (Exception ex) {
                log.error("Upsert 每日一练任务失败，尝试回退到查询已有任务: studentId={}, date={}", dto.getStudentId(), taskDate, ex);
                LambdaQueryWrapper<DailyPracticeTask> existWrapper = new LambdaQueryWrapper<>();
                existWrapper.eq(DailyPracticeTask::getStudentId, dto.getStudentId())
                        .eq(DailyPracticeTask::getSubject, dto.getSubject())
                        .eq(DailyPracticeTask::getTaskDate, taskDate);
                Optional.ofNullable(dto.getGrade()).filter(s -> !s.isBlank())
                        .ifPresent(g -> existWrapper.eq(DailyPracticeTask::getGrade, g));
                Optional.ofNullable(dto.getTerm()).filter(s -> !s.isBlank())
                        .ifPresent(t -> existWrapper.eq(DailyPracticeTask::getTerm, normalizeTerm(t)));
                Optional.ofNullable(dto.getTextbookVersion()).filter(s -> !s.isBlank())
                        .ifPresent(v -> existWrapper.eq(DailyPracticeTask::getTextbookVersion, v));

                DailyPracticeTask existing = taskMapper.selectOne(existWrapper);
                if (existing != null) {
                    log.info("查询到已有任务，返回已存在任务: taskId={}", existing.getId());
                    return existing;
        }
                throw new BusinessException("创建每日一练任务失败，请稍后重试");
            }
        }
    }
    
    /**
     * 学期格式归一化：将"上册/下册/上学期/下学期"等输入统一为"上学期/下学期"，
     * 用于写入 daily_practice_task.term（受 chk_dpt_term 约束）。
     */
    private String normalizeTerm(String term) {
        if (term == null) {
            return null;
        }
        if (term.contains("上")) {
            return "上学期";
        } else if (term.contains("下")) {
            return "下学期";
        }
        return term;
    }

    /**
     * 将归一化的学期格式转换回question表中使用的格式：
     * "上学期" -> "上册", "下学期" -> "下册"
     */
    private String convertNormalizedTermToQuestionSemester(String normalizedTerm) {
        if (normalizedTerm == null) {
            return null;
        }
        if ("上学期".equals(normalizedTerm)) {
            return "上册";
        } else if ("下学期".equals(normalizedTerm)) {
            return "下册";
        }
        return normalizedTerm;
    }

    
    /**
     * 获取学生最近N天已做题目ID列表（用于去重）
     */
    private List<String> getRecentAnsweredQuestionIds(String studentId, String subject, int days) {
        LocalDateTime startTime = LocalDateTime.now().minusDays(days);
        List<StudentAnswerRecord> records = studentAnswerRecordMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                        .eq(StudentAnswerRecord::getStudentId, studentId)
                        .eq(StudentAnswerRecord::getSubjectCode, subject)
                        .ge(StudentAnswerRecord::getCreatedTime, startTime));
        
        return records.stream()
                .map(StudentAnswerRecord::getQuestionId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }
    
    /**
     * 随机抽取题目（10题，只有1道难度5，其余9道在难度2-4中随机分配）
     * ⭐ 新迁移方案：章节 → 知识点 → 题型 → 题目
     * @param chapterIds 章节ID列表
     * @param semesters 章节实际的学期值集合（支持多个学期）
     */
    private List<Question> selectRandomQuestionsByChapters(String grade, String subject, Set<String> semesters,
                                                          String edition, List<String> chapterIds,
                                                          List<String> excludeIds, int totalCount) {
        // 1. 通过章节ID查询关联的知识点ID列表
        List<String> knowledgePointIds = new ArrayList<>();
        for (String chapterId : chapterIds) {
            List<String> kpIds = chapterKnowledgePointMapper.selectKnowledgePointIdsByChapterId(chapterId);
            if (kpIds != null && !kpIds.isEmpty()) {
                knowledgePointIds.addAll(kpIds);
            }
        }
        
        // 去重
        knowledgePointIds = knowledgePointIds.stream().distinct().collect(Collectors.toList());
        
        if (knowledgePointIds.isEmpty()) {
            log.warn("章节下没有关联的知识点，无法生成题目: chapterIds={}", chapterIds);
            throw new BusinessException("无法生成题目：章节下没有关联的知识点，请检查章节与知识点映射");
        }
        
        log.info("通过章节找到 {} 个知识点: chapterIds={}, knowledgePointIds={}", 
                knowledgePointIds.size(), chapterIds, knowledgePointIds);
        
        // 2. 从 PG 直接按“章节 -> 知识点 -> 题目”链路抽题
        List<Question> questions = new ArrayList<>();
        int level5Count = 0;
        int level4FallbackCount = 0;
        int level2Count = 0;
        int level3Count = 0;
        int level4Count = 0;
        List<String> updatedExcludeIds = new ArrayList<>(excludeIds);
        java.util.Random random = new java.util.Random();

        // 先抽 1 道难度 5（失败则降级 4）
        List<String> level5Ids = questionKnowledgePointTypeMapper.selectQuestionIdsByChaptersAndMeta(
                chapterIds, grade, subject, new ArrayList<>(semesters), edition, 5);
        level5Ids = level5Ids.stream()
                .filter(id -> !updatedExcludeIds.contains(id))
                    .collect(Collectors.toList());

        if (!level5Ids.isEmpty()) {
            Collections.shuffle(level5Ids, random);
            String pick = level5Ids.get(0);
            List<Question> level5Questions = questionMapper.selectBatchIds(Collections.singletonList(pick));
            if (!level5Questions.isEmpty()) {
                questions.addAll(level5Questions);
                level5Count += level5Questions.size();
                updatedExcludeIds.add(pick);
            } else {
                log.warn("难度5题ID在 PG question 表中不存在: {}", pick);
            }
        } else {
            List<String> level4IdsFallback = questionKnowledgePointTypeMapper.selectQuestionIdsByChaptersAndMeta(
                    chapterIds, grade, subject, new ArrayList<>(semesters), edition, 4);
            level4IdsFallback = level4IdsFallback.stream()
                    .filter(id -> !updatedExcludeIds.contains(id))
                        .collect(Collectors.toList());
            if (!level4IdsFallback.isEmpty()) {
                Collections.shuffle(level4IdsFallback, random);
                String pick = level4IdsFallback.get(0);
                List<Question> level4Questions = questionMapper.selectBatchIds(Collections.singletonList(pick));
                if (!level4Questions.isEmpty()) {
                    questions.addAll(level4Questions);
                    level4FallbackCount += level4Questions.size();
                    updatedExcludeIds.add(pick);
                } else {
                    log.warn("难度5降级为4时，题ID在 PG question 表中不存在: {}", pick);
                }
            } else {
                log.warn("难度5与兜底4在 PG 条件下均无题: grade={}, subject={}, semesters={}, edition={}, chapterIds.size={}, actualSemestersValues={}",
                        grade, subject, semesters, edition, chapterIds.size(), semesters);
            }
        }
        
        // 抽取剩余题目（难度2-4随机）
        while (questions.size() < totalCount) {
        int remaining = totalCount - questions.size();
            if (remaining <= 0) break;

            int randomDifficulty = List.of(2, 3, 4).get(random.nextInt(3));
            List<String> ids = questionKnowledgePointTypeMapper.selectQuestionIdsByChaptersAndMeta(
                    chapterIds, grade, subject, new ArrayList<>(semesters), edition, randomDifficulty);
            ids = ids.stream()
                    .filter(id -> !updatedExcludeIds.contains(id))
                    .collect(Collectors.toList());

            if (ids.isEmpty()) {
                    boolean found = false;
                for (int difficulty : List.of(2, 3, 4)) {
                    if (difficulty == randomDifficulty) continue;
                    List<String> alt = questionKnowledgePointTypeMapper.selectQuestionIdsByChaptersAndMeta(
                            chapterIds, grade, subject, new ArrayList<>(semesters), edition, difficulty);
                    alt = alt.stream()
                            .filter(id -> !updatedExcludeIds.contains(id))
                            .collect(Collectors.toList());
                    if (!alt.isEmpty()) {
                        ids = alt;
                        randomDifficulty = difficulty;
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                    log.warn("难度2-4在 PG 条件下均无可用题: grade={}, subject={}, semesters={}, edition={}, chapterIds.size={}",
                            grade, subject, semesters, edition, chapterIds.size());
                        break;
                    }
                }
                
            Collections.shuffle(ids, random);
            String pick = ids.get(0);
            List<Question> qs = questionMapper.selectBatchIds(Collections.singletonList(pick));
            if (!qs.isEmpty()) {
                questions.addAll(qs);
                Integer d = qs.get(0).getDifficultyLevel();
                if (d != null) {
                    if (d == 2) level2Count++;
                    else if (d == 3) level3Count++;
                    else if (d == 4) level4Count++;
                }
                updatedExcludeIds.add(pick);
            } else {
                log.warn("难度{}题ID在 PG question 表中不存在: {}", randomDifficulty, pick);
                }
            }

        if (questions.size() < totalCount) {
            log.warn(
                    "题目不足: 需要{}题，实际{}题，grade={}, subject={}, semesters={}, edition={}, chapterIds.size={}，" +
                            "level5Count={}, level4FallbackCount={}, level2Count={}, level3Count={}, level4Count={}",
                    totalCount, questions.size(), grade, subject, semesters, edition, chapterIds.size(),
                    level5Count, level4FallbackCount, level2Count, level3Count, level4Count
            );
        }

        // 如果最终没有抽到任何题目，抛出业务异常，避免创建空题单
        if (questions.isEmpty()) {
            log.error("抽题失败：在给定条件下未抽到任何题目，grade={}, subject={}, chapterIds.size={}, semesters={}, edition={}",
                    grade, subject, chapterIds.size(), semesters, edition);
            throw new BusinessException("无法生成题目：在指定章节与筛选条件下未找到可用题目，请检查题库与知识点映射");
        }
        
        // 5. 打乱题目顺序（确保随机性）
        Collections.shuffle(questions);
        
        return questions;
    }

    /**
     * 提交任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void submitTask(String taskId, DailyPracticeSubmitDTO dto) {
        DailyPracticeTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }

        DailyPracticeRecord record = recordMapper.selectOne(
                new LambdaQueryWrapper<DailyPracticeRecord>().eq(DailyPracticeRecord::getTaskId, taskId));
        if (record == null) {
            record = new DailyPracticeRecord();
            record.setTaskId(taskId);
        }
        record.setSubmitAt(LocalDateTime.now());
        record.setCorrectCount(dto.getCorrectCount());
        record.setTotalQuestions(dto.getTotalQuestions());
        record.setTotalTimeSec(dto.getTotalTimeSec());
        record.setStreakAfterSubmit(Optional.ofNullable(dto.getStreakAfterSubmit()).orElse(0));
        record.setDetail(toJsonNode(dto.getDetail()));

        if (record.getId() == null) {
            recordMapper.insert(record);
        } else {
            recordMapper.updateById(record);
        }

        task.setStatus(Boolean.TRUE.equals(task.getIsMakeup())
                ? DailyPracticeTaskStatus.MAKEUP_DONE.name()
                : DailyPracticeTaskStatus.DONE.name());
        task.setUpdatedTime(LocalDateTime.now());
        taskMapper.updateById(task);
    }

    /**
     * 开始作答：将任务状态标为 DOING（仅当当前状态为 PENDING 时变更）
     */
    @Transactional(rollbackFor = Exception.class)
    public DailyPracticeTaskVO startTask(String taskId) {
        DailyPracticeTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }
        String current = task.getStatus();
        if (DailyPracticeTaskStatus.DONE.name().equals(current) || DailyPracticeTaskStatus.MAKEUP_DONE.name().equals(current)) {
            // 已完成不允许再开始
            throw new BusinessException("任务已完成，不能开始作答");
        }
        if (!DailyPracticeTaskStatus.DOING.name().equals(current)) {
            // 仅在非 DOING 时更新为 DOING（通常从 PENDING -> DOING）
            task.setStatus(DailyPracticeTaskStatus.DOING.name());
            task.setUpdatedTime(LocalDateTime.now());
            taskMapper.updateById(task);
            log.info("任务标记为 DOING: taskId={}, previousStatus={}", taskId, current);
        } else {
            log.info("任务已处于 DOING 状态: taskId={}", taskId);
        }
        DailyPracticeTask updated = taskMapper.selectById(taskId);
        DailyPracticeTaskVO vo = convertToTaskVO(updated);
        // 如果转换后 questions 为空，但 DB 中 question_snapshot 非空，尝试使用 ObjectMapper 做一次强制转换（容错）
        try {
            if ((vo.getQuestions() == null || vo.getQuestions().isEmpty())
                    && updated != null
                    && updated.getQuestionSnapshot() != null
                    && updated.getQuestionSnapshot().isArray()) {
                List<DailyPracticeQuestionVO> forced = OBJECT_MAPPER.convertValue(
                        updated.getQuestionSnapshot(),
                        new TypeReference<List<DailyPracticeQuestionVO>>() {});
                if (forced != null && !forced.isEmpty()) {
                    vo.setQuestions(forced);
                    log.warn("startTask: fallback 强制解析 questionSnapshot 成功，questions.size={}", forced.size());
                }
            }
        } catch (Exception e) {
            log.warn("startTask: fallback 解析 questionSnapshot 失败", e);
        }
        return vo;
    }

    /**
     * 补做解锁
     */
    @Transactional(rollbackFor = Exception.class)
    public DailyPracticeMakeupVO unlockMakeup(String taskId, DailyPracticeMakeupDTO dto) {
        DailyPracticeTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }

        Long exists = makeupMapper.selectCount(new LambdaQueryWrapper<DailyPracticeMakeup>()
                .eq(DailyPracticeMakeup::getTaskId, taskId)
                .eq(DailyPracticeMakeup::getStatus, DailyPracticeMakeupStatus.UNLOCKED.name()));
        if (exists != null && exists > 0) {
            throw new BusinessException("任务已处于补做解锁状态");
        }

        DailyPracticeMakeup makeup = new DailyPracticeMakeup();
        makeup.setTaskId(taskId);
        makeup.setStatus(DailyPracticeMakeupStatus.UNLOCKED.name());
        makeup.setCostPoints(Optional.ofNullable(dto.getCostPoints()).orElse(0));
        makeup.setUnlockChannel(dto.getUnlockChannel());
        makeup.setOperatorId(dto.getOperatorId());
        makeup.setOperatorName(dto.getOperatorName());
        makeup.setRemark(dto.getRemark());
        makeup.setUnlockedAt(LocalDateTime.now());
        makeupMapper.insert(makeup);

        task.setMakeupAllowed(true);
        task.setIsMakeup(true);
        task.setStatus(DailyPracticeTaskStatus.MAKEUP_PENDING.name());
        task.setUpdatedTime(LocalDateTime.now());
        taskMapper.updateById(task);

        return convertToMakeupVO(makeup);
    }

    private void ensureUniqueTask(String studentId, String subject, LocalDate taskDate) {
        Long count = taskMapper.selectCount(new LambdaQueryWrapper<DailyPracticeTask>()
                .eq(DailyPracticeTask::getStudentId, studentId)
                .eq(DailyPracticeTask::getSubject, subject)
                .eq(DailyPracticeTask::getTaskDate, taskDate));
        if (count != null && count > 0) {
            throw new BusinessException(String.format("学生 %s %s 当天已存在任务", studentId, taskDate));
        }
    }

    private boolean hasLevel5Question(List<DailyPracticeQuestionDTO> questions) {
        if (questions == null) {
            return false;
        }
        return questions.stream()
                .anyMatch(q -> q.getDifficultyLevel() != null && q.getDifficultyLevel() >= 5);
    }

    private JsonNode toJsonNode(Object value) {
        return value == null ? null : OBJECT_MAPPER.valueToTree(value);
    }

    private DailyPracticeTaskVO convertToTaskVO(DailyPracticeTask task) {
        DailyPracticeTaskVO vo = new DailyPracticeTaskVO();
        BeanUtils.copyProperties(task, vo);
        vo.setMakeupTask(Boolean.TRUE.equals(task.getIsMakeup()));
        vo.setStatusLabel(statusLabel(task.getStatus()));
        vo.setQuestions(readList(task.getQuestionSnapshot(), DailyPracticeQuestionVO.class));
        vo.setChapterScope(readList(task.getChapterScope(), DailyPracticeChapterScopeVO.class));
        return vo;
    }

    private DailyPracticeMakeupVO convertToMakeupVO(DailyPracticeMakeup makeup) {
        DailyPracticeMakeupVO vo = new DailyPracticeMakeupVO();
        BeanUtils.copyProperties(makeup, vo);
        return vo;
    }

    private boolean isDoneStatus(String status) {
        return Objects.equals(status, DailyPracticeTaskStatus.DONE.name())
                || Objects.equals(status, DailyPracticeTaskStatus.MAKEUP_DONE.name());
    }

    private String statusLabel(String status) {
        try {
            return DailyPracticeTaskStatus.valueOf(status).getLabel();
        } catch (Exception ignore) {
            return status;
        }
    }

    private <T> List<T> readList(JsonNode node, Class<T> clazz) {
        if (node == null || node.isNull()) {
            return Collections.emptyList();
        }
        if (node.isArray()) {
            List<T> list = new ArrayList<>();
            node.forEach(item -> {
                try {
                    list.add(OBJECT_MAPPER.treeToValue(item, clazz));
                } catch (Exception e) {
                    log.warn("Failed to convert json node to {}", clazz.getSimpleName(), e);
                }
            });
            return list;
        }
        return Collections.emptyList();
    }
}

