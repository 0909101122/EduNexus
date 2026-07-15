package com.business.integration.service;

import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.ChapterCreateDTO;
import com.business.integration.dto.ChapterUpdateDTO;
import com.business.integration.dto.SectionCreateDTO;
import com.business.integration.dto.SectionUpdateDTO;
import com.business.integration.entity.Chapter;
import com.business.integration.entity.ChapterKnowledgePoint;
import com.business.integration.mapper.ChapterKnowledgePointMapper;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.vo.ChapterVO;
import com.business.integration.vo.KnowledgePointVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 章节服务
 *
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Service
@Slf4j
public class ChapterService {

    @Autowired
    private ChapterMapper chapterMapper;

    @Autowired
    private ChapterKnowledgePointMapper chapterKnowledgePointMapper;

    @Autowired
    private Neo4jKnowledgePointRepository neo4jKnowledgePointRepository;

    /**
     * 查询章节列表（按年级排序）
     */
    public List<ChapterVO> getList(String grade, String subjectType, String semester, String edition, String keyword) {
        Map<String, Object> params = new HashMap<>();
        params.put("grade", grade);
        params.put("subjectType", subjectType);
        params.put("semester", semester);
        params.put("edition", edition);
        params.put("keyword", keyword);

        List<Chapter> list = chapterMapper.selectByParams(params);
        
        // 按年级排序（使用年级排序比较器）
        list.sort((c1, c2) -> {
            int gradeCompare = compareGrade(c1.getGrade(), c2.getGrade());
            if (gradeCompare != 0) return gradeCompare;
            
            // 年级相同，按学科排序
            int subjectCompare = (c1.getSubjectType() != null ? c1.getSubjectType() : "")
                    .compareTo(c2.getSubjectType() != null ? c2.getSubjectType() : "");
            if (subjectCompare != 0) return subjectCompare;
            
            // 学科相同，按学期排序（上册在前）
            int semesterCompare = (c1.getSemester() != null ? c1.getSemester() : "")
                    .compareTo(c2.getSemester() != null ? c2.getSemester() : "");
            if (semesterCompare != 0) return semesterCompare;
            
            // 学期相同，按章节号排序
            int chapterCompare = compareChapterNumber(c1.getChapterNumber(), c2.getChapterNumber());
            if (chapterCompare != 0) return chapterCompare;
            
            // 章节号相同，按节号排序
            return compareSectionNumber(c1.getSectionNumber(), c2.getSectionNumber());
        });
        
        Map<String, List<Chapter>> sectionGroup = list.stream()
                .filter(item -> item.getParentId() != null)
                .collect(Collectors.groupingBy(Chapter::getParentId));

        List<ChapterVO> chapterVOList = list.stream()
                .filter(item -> item.getParentId() == null)
                .map(this::convertToVO)
                .collect(Collectors.toList());

        for (ChapterVO chapterVO : chapterVOList) {
            List<Chapter> sections = sectionGroup.get(chapterVO.getId());
            if (sections != null && !sections.isEmpty()) {
                List<ChapterVO> sectionVOs = sections.stream()
                        .map(this::convertToVO)
                        .collect(Collectors.toList());
                chapterVO.setChildren(sectionVOs);
            }
        }

        return chapterVOList;
    }
    
    /**
     * 年级排序比较器
     */
    private int compareGrade(String g1, String g2) {
        if (g1 == null && g2 == null) return 0;
        if (g1 == null) return 1;
        if (g2 == null) return -1;
        
        // 定义年级顺序
        String[] gradeOrder = {
            "一年级", "二年级", "三年级", "四年级", "五年级", "六年级",
            "初一", "初二", "初三", "高一", "高二", "高三"
        };
        
        int idx1 = -1, idx2 = -1;
        for (int i = 0; i < gradeOrder.length; i++) {
            if (gradeOrder[i].equals(g1)) idx1 = i;
            if (gradeOrder[i].equals(g2)) idx2 = i;
        }
        
        if (idx1 == -1 && idx2 == -1) return g1.compareTo(g2);
        if (idx1 == -1) return 1;
        if (idx2 == -1) return -1;
        
        return Integer.compare(idx1, idx2);
    }
    
    /**
     * 章节号排序比较器（支持"第一章"、"第1章"、"1"等格式）
     */
    private int compareChapterNumber(String c1, String c2) {
        if (c1 == null && c2 == null) return 0;
        if (c1 == null) return 1;
        if (c2 == null) return -1;
        
        // 提取数字
        Integer num1 = extractNumber(c1);
        Integer num2 = extractNumber(c2);
        
        if (num1 == null && num2 == null) return c1.compareTo(c2);
        if (num1 == null) return 1;
        if (num2 == null) return -1;
        
        return Integer.compare(num1, num2);
    }
    
    /**
     * 节号排序比较器
     */
    private int compareSectionNumber(String s1, String s2) {
        if (s1 == null && s2 == null) return 0;
        if (s1 == null) return 1;
        if (s2 == null) return -1;
        
        Integer num1 = extractNumber(s1);
        Integer num2 = extractNumber(s2);
        
        if (num1 == null && num2 == null) return s1.compareTo(s2);
        if (num1 == null) return 1;
        if (num2 == null) return -1;
        
        return Integer.compare(num1, num2);
    }
    
    /**
     * 从字符串中提取数字（支持"第一章"、"第1章"、"1"等格式）
     */
    private Integer extractNumber(String str) {
        if (str == null || str.isEmpty()) return null;
        
        // 移除所有非数字字符，提取数字
        String digits = str.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 获取章节详情（包含关联的知识点和子章节）
     */
    public ChapterVO getById(String id) {
        Chapter entity = chapterMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException("章节不存在");
        }

        ChapterVO vo = convertToVO(entity);

        // 查询关联的知识点（从 Neo4j 查询）
        List<String> knowledgePointIds = chapterKnowledgePointMapper.selectKnowledgePointIdsByChapterId(id);
        if (!knowledgePointIds.isEmpty()) {
            // 从 Neo4j 批量查询知识点
            List<Neo4jKnowledgePoint> neo4jKps = neo4jKnowledgePointRepository.findAllById(knowledgePointIds);
            
            // 转换为 VO，并保持原有的排序（根据关联表中的 sortOrder）
            Map<String, Integer> sortOrderMap = new HashMap<>();
            List<ChapterKnowledgePoint> relations = chapterKnowledgePointMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ChapterKnowledgePoint>()
                            .eq(ChapterKnowledgePoint::getChapterId, id)
                            .in(ChapterKnowledgePoint::getKnowledgePointId, knowledgePointIds)
            );
            for (ChapterKnowledgePoint relation : relations) {
                sortOrderMap.put(relation.getKnowledgePointId(), relation.getSortOrder());
            }
            
            // 转换为 VO 并排序
            List<KnowledgePointVO> knowledgePoints = neo4jKps.stream()
                    .map(this::convertNeo4jToVO)
                    .sorted((kp1, kp2) -> {
                        Integer order1 = sortOrderMap.getOrDefault(kp1.getId(), Integer.MAX_VALUE);
                        Integer order2 = sortOrderMap.getOrDefault(kp2.getId(), Integer.MAX_VALUE);
                        return order1.compareTo(order2);
                    })
                    .collect(Collectors.toList());
            
            vo.setKnowledgePoints(knowledgePoints);
            vo.setKnowledgePointCount(knowledgePoints.size());
            log.debug("从 Neo4j 查询章节关联的知识点: chapterId={}, count={}", id, knowledgePoints.size());
        } else {
            vo.setKnowledgePointCount(0);
        }

        // 如果是章（parent_id 为 null），查询子章节（节）
        if (entity.getParentId() == null) {
            List<Chapter> sections = chapterMapper.selectByParentId(id);
            if (!sections.isEmpty()) {
                List<ChapterVO> sectionVOs = sections.stream()
                        .map(this::convertToVO)
                        .collect(Collectors.toList());
                vo.setChildren(sectionVOs);
            }
        }

        return vo;
    }

    /**
     * 新增章
     */
    @Transactional(rollbackFor = Exception.class)
    public String createChapter(ChapterCreateDTO dto) {
        Chapter entity = new Chapter();
        BeanUtils.copyProperties(dto, entity);
        entity.setParentId(null);
        entity.setSectionName(null);
        entity.setSectionNumber(null);
        entity.setName(generateDisplayName(dto.getChapterName(), null));
        entity.setIsEnabled(dto.getIsEnabled() != null ? dto.getIsEnabled() : Boolean.TRUE);
        entity.setCreatedTime(LocalDateTime.now());
        entity.setUpdatedTime(LocalDateTime.now());

        chapterMapper.insert(entity);
        log.info("新增章成功: id={}, chapterName={}, grade={}, subjectType={}",
                entity.getId(), entity.getChapterName(), entity.getGrade(), entity.getSubjectType());
        return entity.getId();
    }

    /**
     * 批量新增节
     */
    @Transactional(rollbackFor = Exception.class)
    public List<String> batchCreateSections(String chapterId, List<SectionCreateDTO> sections) {
        if (sections == null || sections.isEmpty()) {
            throw new BusinessException("请至少添加一个节");
        }

        Chapter parent = chapterMapper.selectById(chapterId);
        if (parent == null) {
            throw new BusinessException("父章节不存在");
        }
        if (parent.getParentId() != null) {
            throw new BusinessException("只能在章下创建节");
        }

        List<String> ids = new ArrayList<>();
        for (SectionCreateDTO sectionDTO : sections) {
            Chapter section = buildSectionFromDTO(parent, sectionDTO);
            chapterMapper.insert(section);
            ids.add(section.getId());

            if (sectionDTO.getKnowledgePointIds() != null && !sectionDTO.getKnowledgePointIds().isEmpty()) {
                addKnowledgePointsToChapter(section.getId(), sectionDTO.getKnowledgePointIds());
            }
        }

        log.info("批量新增节成功: chapterId={}, count={}", chapterId, ids.size());
        return ids;
    }

    /**
     * 更新章
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateChapter(String id, ChapterUpdateDTO dto) {
        Chapter existing = chapterMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("章节不存在");
        }
        if (existing.getParentId() != null) {
            throw new BusinessException("该记录为节，请使用节更新接口");
        }

        Chapter entity = new Chapter();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);
        entity.setParentId(null);
        entity.setSectionName(null);
        entity.setSectionNumber(null);
        entity.setName(generateDisplayName(dto.getChapterName(), null));
        Boolean enabled = dto.getIsEnabled() != null ? dto.getIsEnabled() : existing.getIsEnabled();
        entity.setIsEnabled(enabled != null ? enabled : Boolean.TRUE);
        entity.setUpdatedTime(LocalDateTime.now());
        chapterMapper.updateById(entity);
        log.info("更新章成功: id={}, chapterName={}", id, entity.getChapterName());
    }

    /**
     * 更新节
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateSection(String id, SectionUpdateDTO dto) {
        Chapter existing = chapterMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("节不存在");
        }
        if (existing.getParentId() == null) {
            throw new BusinessException("该记录为章，请使用章更新接口");
        }

        String targetParentId = dto.getParentId() != null ? dto.getParentId() : existing.getParentId();
        Chapter parent = chapterMapper.selectById(targetParentId);
        if (parent == null) {
            throw new BusinessException("父章节不存在");
        }
        if (parent.getParentId() != null) {
            throw new BusinessException("节只能归属于章");
        }

        Chapter entity = new Chapter();
        entity.setId(id);
        entity.setParentId(parent.getId());
        entity.setChapterName(parent.getChapterName());
        entity.setChapterNumber(parent.getChapterNumber());
        entity.setGrade(parent.getGrade());
        entity.setSubjectType(parent.getSubjectType());
        entity.setSemester(parent.getSemester());
        entity.setEdition(parent.getEdition());
        entity.setSectionName(dto.getSectionName());
        entity.setSectionNumber(dto.getSectionNumber());
        entity.setOverview(dto.getOverview());
        entity.setSortOrder(dto.getSortOrder());
        Boolean enabled = dto.getIsEnabled() != null ? dto.getIsEnabled() : existing.getIsEnabled();
        entity.setIsEnabled(enabled != null ? enabled : Boolean.TRUE);
        entity.setName(generateDisplayName(parent.getChapterName(), dto.getSectionName()));
        
        // 学习周期继承逻辑：未填写时继承所属章的日期
        if (dto.getStartDate() != null) {
            entity.setStartDate(dto.getStartDate());
        } else {
            entity.setStartDate(parent.getStartDate());
        }
        if (dto.getEndDate() != null) {
            entity.setEndDate(dto.getEndDate());
        } else {
            entity.setEndDate(parent.getEndDate());
        }
        
        entity.setUpdatedTime(LocalDateTime.now());

        chapterMapper.updateById(entity);
        log.info("更新节成功: id={}, sectionName={}, parentId={}", id, entity.getSectionName(), entity.getParentId());
    }

    /**
     * 删除章节
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String id) {
        Chapter existing = chapterMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("章节不存在");
        }

        // 删除关联的知识点关系
        chapterKnowledgePointMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ChapterKnowledgePoint>()
                        .eq(ChapterKnowledgePoint::getChapterId, id)
        );

        // 如果是章，同步删除其下的节
        if (existing.getParentId() == null) {
            List<Chapter> sections = chapterMapper.selectByParentId(id);
            for (Chapter section : sections) {
                delete(section.getId());
            }
        }

        // 删除章节
        chapterMapper.deleteById(id);
        log.info("删除章节成功: id={}", id);
    }

    /**
     * 为章节添加知识点
     */
    @Transactional(rollbackFor = Exception.class)
    public void addKnowledgePointsToChapter(String chapterId, List<String> knowledgePointIds) {
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }

        // 批量添加关联（知识点数据在 Neo4j，只需建立关联关系）
        for (int i = 0; i < knowledgePointIds.size(); i++) {
            String kpId = knowledgePointIds.get(i);

            // 检查是否已存在关联
            List<ChapterKnowledgePoint> existing = chapterKnowledgePointMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ChapterKnowledgePoint>()
                            .eq(ChapterKnowledgePoint::getChapterId, chapterId)
                            .eq(ChapterKnowledgePoint::getKnowledgePointId, kpId)
            );

            if (existing.isEmpty()) {
                ChapterKnowledgePoint relation = new ChapterKnowledgePoint();
                relation.setChapterId(chapterId);
                relation.setKnowledgePointId(kpId);
                relation.setSortOrder(i + 1);
                relation.setCreatedTime(LocalDateTime.now());
                relation.setUpdatedTime(LocalDateTime.now());
                chapterKnowledgePointMapper.insert(relation);
                log.info("✅ 添加章节知识点关联: chapterId={}, kpId={}, sortOrder={}", 
                        chapterId, kpId, i + 1);
            } else {
                log.debug("章节知识点关联已存在: chapterId={}, kpId={}", chapterId, kpId);
            }
        }

        log.info("为章节添加知识点成功: chapterId={}, count={}", chapterId, knowledgePointIds.size());
    }

    /**
     * 从章节移除知识点
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeKnowledgePointFromChapter(String chapterId, String knowledgePointId) {
        // 删除关联关系
        chapterKnowledgePointMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ChapterKnowledgePoint>()
                        .eq(ChapterKnowledgePoint::getChapterId, chapterId)
                        .eq(ChapterKnowledgePoint::getKnowledgePointId, knowledgePointId)
        );

        log.info("从章节移除知识点成功: chapterId={}, knowledgePointId={}", chapterId, knowledgePointId);
    }

    /**
     * 根据章节的年级、学科、学期、教材版本查询知识点列表（用于选择知识点）
     * ⭐ 从 Neo4j 图数据库查询知识点，支持同步章节模式和答题模式
     */
    public List<KnowledgePointVO> getKnowledgePointsByChapter(String chapterId) {
        Chapter chapter = chapterMapper.selectById(chapterId);
        if (chapter == null) {
            throw new BusinessException("章节不存在");
        }

        // 从 Neo4j 查询知识点：根据章节的年级、学科、学期、教材版本
        List<Neo4jKnowledgePoint> neo4jKps = neo4jKnowledgePointRepository.findByGradeAndSubjectAndSemesterAndEdition(
                chapter.getGrade(),
                chapter.getSubjectType(),
                chapter.getSemester(),
                chapter.getEdition()
        );

        log.info("从 Neo4j 查询知识点: chapterId={}, grade={}, subjectType={}, semester={}, edition={}, count={}",
                chapterId, chapter.getGrade(), chapter.getSubjectType(), chapter.getSemester(), 
                chapter.getEdition(), neo4jKps.size());

        // 转换为 VO
        return neo4jKps.stream()
                .map(this::convertNeo4jToVO)
                .collect(Collectors.toList());
    }

    /**
     * 根据知识点查询已关联的章节列表
     */
    public List<ChapterVO> getChaptersByKnowledgePoint(String knowledgePointId) {
        if (knowledgePointId == null || knowledgePointId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Chapter> chapters = chapterKnowledgePointMapper.selectChaptersByKnowledgePointId(knowledgePointId);
        if (chapters == null || chapters.isEmpty()) {
            return Collections.emptyList();
        }

        return chapters.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 生成显示名称
     * 如果有节名，显示"章名 - 节名"；如果只有章名，显示章名
     */
    private String generateDisplayName(String chapterName, String sectionName) {
        if (chapterName == null || chapterName.trim().isEmpty()) {
            return sectionName != null ? sectionName : "";
        }
        
        if (sectionName != null && !sectionName.trim().isEmpty()) {
            return chapterName + " - " + sectionName;
        }
        
        return chapterName;
    }

    /**
     * 转换为 VO
     */
    private ChapterVO convertToVO(Chapter entity) {
        ChapterVO vo = new ChapterVO();
        BeanUtils.copyProperties(entity, vo);

        // 统计关联的知识点数量
        List<String> knowledgePointIds = chapterKnowledgePointMapper.selectKnowledgePointIdsByChapterId(entity.getId());
        vo.setKnowledgePointCount(knowledgePointIds != null ? knowledgePointIds.size() : 0);

        return vo;
    }

    private Chapter buildSectionFromDTO(Chapter parent, SectionCreateDTO dto) {
        Chapter section = new Chapter();
        section.setParentId(parent.getId());
        section.setChapterName(parent.getChapterName());
        section.setChapterNumber(parent.getChapterNumber());
        section.setGrade(parent.getGrade());
        section.setSubjectType(parent.getSubjectType());
        section.setSemester(parent.getSemester());
        section.setEdition(parent.getEdition());
        section.setSectionName(dto.getSectionName());
        section.setSectionNumber(dto.getSectionNumber());
        section.setOverview(dto.getOverview());
        section.setSortOrder(dto.getSortOrder());
        section.setIsEnabled(dto.getIsEnabled() != null ? dto.getIsEnabled() : Boolean.TRUE);
        section.setName(generateDisplayName(parent.getChapterName(), dto.getSectionName()));
        
        // 学习周期继承逻辑：未填写时继承所属章的日期
        if (dto.getStartDate() != null) {
            section.setStartDate(dto.getStartDate());
        } else {
            section.setStartDate(parent.getStartDate());
        }
        if (dto.getEndDate() != null) {
            section.setEndDate(dto.getEndDate());
        } else {
            section.setEndDate(parent.getEndDate());
        }
        
        section.setCreatedTime(LocalDateTime.now());
        section.setUpdatedTime(LocalDateTime.now());
        return section;
    }

    /**
     * 将 Neo4jKnowledgePoint 转换为 KnowledgePointVO
     */
    private KnowledgePointVO convertNeo4jToVO(Neo4jKnowledgePoint neo4jKp) {
        KnowledgePointVO vo = new KnowledgePointVO();
        vo.setId(neo4jKp.getId());
        vo.setName(neo4jKp.getName());
        vo.setDescription(neo4jKp.getDescription());
        vo.setSubjectType(neo4jKp.getSubject());
        // 注意：Neo4j 中使用 grade，PostgreSQL 中使用 gradeRange，这里统一使用 grade
        vo.setGradeRange(neo4jKp.getGrade());
        vo.setIsEnabled(true); // Neo4j 中的知识点默认启用
        // set difficulty / importance
        vo.setDifficulty(neo4jKp.getInherentDifficulty());
        vo.setImportance(neo4jKp.getImportance());

        // 查询并设置前置依赖（只取 id 列表）
        try {
            java.util.List<Neo4jKnowledgePoint> pres = neo4jKnowledgePointRepository.findPrerequisites(neo4jKp.getId());
            if (pres != null && !pres.isEmpty()) {
                java.util.List<String> presIds = pres.stream().map(Neo4jKnowledgePoint::getId).collect(java.util.stream.Collectors.toList());
                vo.setPrereqs(presIds);
                vo.setHasPrereqs(true);
            } else {
                vo.setPrereqs(java.util.Collections.emptyList());
                vo.setHasPrereqs(false);
            }
        } catch (Exception e) {
            log.warn("查询知识点前置依赖失败: kpId={}", neo4jKp.getId(), e);
            vo.setPrereqs(java.util.Collections.emptyList());
            vo.setHasPrereqs(false);
        }
        // 其他字段根据需要设置
        return vo;
    }
}

