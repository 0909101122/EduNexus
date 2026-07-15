package com.business.integration.service;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.entity.Chapter;
import com.business.integration.mapper.ChapterKnowledgePointMapper;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.vo.ChapterPracticeQuestionVO;
import com.business.integration.vo.ChapterTreeVO;
import com.business.integration.vo.SectionPracticeResponse;
import com.business.integration.vo.SectionTreeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 学生端同步章节练习服务（不依赖推荐算法）
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ChapterPracticeService {

    private final ChapterMapper chapterMapper;
    private final ChapterKnowledgePointMapper chapterKnowledgePointMapper;
    private final QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;
    private final QuestionMapper questionMapper;

    /**
     * 获取章节-节树，用于学生端“同步章节模式”地图
     */
    public List<ChapterTreeVO> getChapterTree(String grade, String subject, String semester, String edition) {
        Map<String, Object> params = new HashMap<>();
        params.put("grade", normalizeString(grade));
        params.put("subjectType", resolveSubject(subject));
        params.put("semester", normalizeString(semester));
        params.put("edition", normalizeString(edition)); // 直接使用文字版本（数据库已迁移）
        List<Chapter> chapters = chapterMapper.selectByParams(params);
        if (CollectionUtils.isEmpty(chapters)) {
            return Collections.emptyList();
        }

        // 按 parentId 分组，parentId 为空为章，其他为节
        Map<String, List<Chapter>> childrenMap = chapters.stream()
                .filter(c -> c.getParentId() != null && !c.getParentId().trim().isEmpty())
                .collect(Collectors.groupingBy(Chapter::getParentId));

        return chapters.stream()
                .filter(c -> c.getParentId() == null || c.getParentId().trim().isEmpty())
                .sorted(Comparator.comparing(Chapter::getChapterNumber, Comparator.nullsLast(String::compareTo))
                        .thenComparing(Chapter::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
                .map(chapter -> buildChapterTree(chapter, childrenMap))
                .collect(Collectors.toList());
    }

    private ChapterTreeVO buildChapterTree(Chapter chapter, Map<String, List<Chapter>> childrenMap) {
        ChapterTreeVO vo = new ChapterTreeVO();
        vo.setId(chapter.getId());
        vo.setName(Optional.ofNullable(chapter.getName()).orElse(chapter.getChapterName()));
        vo.setOrderIndex(chapter.getSortOrder());
        vo.setChapterNumber(chapter.getChapterNumber());
        vo.setGrade(chapter.getGrade());
        vo.setSubject(chapter.getSubjectType());
        vo.setSemester(chapter.getSemester());
        vo.setEdition(chapter.getEdition());

        List<Chapter> sections = childrenMap.getOrDefault(chapter.getId(), Collections.emptyList());
        List<SectionTreeVO> sectionNodes = sections.stream()
                .sorted(Comparator.comparing((Chapter s) -> parseSectionOrder(s), Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(Chapter::getSectionNumber, Comparator.nullsLast(String::compareTo))
                        .thenComparing(Chapter::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
                .map(this::buildSectionTree)
                .collect(Collectors.toList());
        vo.setSections(sectionNodes);
        return vo;
    }

    private SectionTreeVO buildSectionTree(Chapter section) {
        SectionTreeVO vo = new SectionTreeVO();
        vo.setId(section.getId());

        // 构建显示名称：序号 + 节名
        String displayName = buildSectionDisplayName(section);
        vo.setName(displayName);
        vo.setSectionNumber(section.getSectionNumber());

        List<String> kpIds = chapterKnowledgePointMapper.selectKnowledgePointIdsByChapterId(section.getId());
        boolean hasQuestions = false;
        if (!CollectionUtils.isEmpty(kpIds)) {
            try {
                hasQuestions = questionKnowledgePointTypeMapper.countQuestionsByKnowledgePoints(kpIds) > 0;
            } catch (Exception e) {
                log.warn("检查节下题目数量失败: sectionId={}, err={}", section.getId(), e.getMessage());
            }
        }
        vo.setHasQuestions(hasQuestions);
        return vo;
    }

    /**
     * 按节获取题目（严格节内知识点范围）
     */
    public SectionPracticeResponse getQuestionsBySection(String sectionId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 20;
        }

        Chapter section = chapterMapper.selectById(sectionId);
        if (section == null) {
            throw new BusinessException("节不存在");
        }
        if (section.getParentId() == null || section.getParentId().trim().isEmpty()) {
            throw new BusinessException("仅支持节级别出题");
        }

        List<String> kpIds = chapterKnowledgePointMapper.selectKnowledgePointIdsByChapterId(sectionId);
        if (CollectionUtils.isEmpty(kpIds)) {
            return SectionPracticeResponse.empty(sectionId, section.getName());
        }

        List<String> questionIds = questionKnowledgePointTypeMapper.selectQuestionIdsByKnowledgePoints(kpIds);
        if (CollectionUtils.isEmpty(questionIds)) {
            return SectionPracticeResponse.empty(sectionId, section.getName());
        }

        // 随机打散后截取 limit
        Collections.shuffle(questionIds);
        if (questionIds.size() > limit) {
            questionIds = questionIds.subList(0, limit);
        }

        List<com.business.integration.entity.Question> questions = questionMapper.selectBatchIds(questionIds);
        if (CollectionUtils.isEmpty(questions)) {
            return SectionPracticeResponse.empty(sectionId, section.getName());
        }

        // 只保留单选题
        List<ChapterPracticeQuestionVO> voList = questions.stream()
                .filter(q -> isSingleChoice(q.getQuestionType()))
                .map(q -> {
                    ChapterPracticeQuestionVO vo = new ChapterPracticeQuestionVO();
                    vo.setQuestionId(q.getId());
                    vo.setId(q.getId()); // 兼容前端字段
                    vo.setQuestionType("选择题"); // 单选题统一返回选择题
                    vo.setQuestionContent(q.getQuestionContent());
                    vo.setOptions(q.getOptions() != null ? q.getOptions() : "");
                    vo.setCorrectAnswer(q.getCorrectAnswer());
                    vo.setAnswerAnalysis(q.getAnswerAnalysis());
                    vo.setDifficultyLevel(q.getDifficultyLevel() != null ? q.getDifficultyLevel() : 1);
                    vo.setEstimatedDuration(q.getEstimatedDuration() != null ? q.getEstimatedDuration() : 0);
                    vo.setKnowledgePointId(q.getKnowledgePointLeafId());
                    return vo;
                })
                .collect(Collectors.toList());

        SectionPracticeResponse resp = new SectionPracticeResponse();
        resp.setSectionId(sectionId);
        resp.setSectionName(Optional.ofNullable(section.getName()).orElse(section.getSectionName()));
        resp.setTotalQuestions(voList.size());
        resp.setQuestions(voList);
        return resp;
    }

    /**
     * 将前端的学科英文代码转换为存储的中文学科名；如果前端传中文则原样返回
     */
    private String resolveSubject(String subject) {
        if (subject == null || subject.trim().isEmpty()) {
            return null;
        }
        String s = subject.trim().toLowerCase();
        switch (s) {
            case "math":
            case "数学":
                return "数学";
            case "chinese":
            case "语文":
                return "语文";
            case "english":
            case "英语":
                return "英语";
            default:
                return subject; // 其他学科按原样透传
        }
    }

    private String normalizeString(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }


    /**
     * 构建节的显示名称：序号 + 节名
     * 例如：sectionNumber="1.1", sectionName="集合的概念" -> "第一节 集合的概念"
     */
    private String buildSectionDisplayName(Chapter section) {
        String baseName = Optional.ofNullable(section.getName()).orElse(section.getSectionName());
        if (baseName == null) {
            baseName = "未命名节";
        }

        String sectionNumber = section.getSectionNumber();
        if (sectionNumber == null || sectionNumber.trim().isEmpty()) {
            return baseName;
        }

        // 解析节序号，支持格式如 "1.1", "1.2", "2.1" 等
        String chineseOrder = convertToChineseOrder(sectionNumber);
        if (chineseOrder != null) {
            return chineseOrder + " " + baseName;
        }

        // 如果无法解析序号，直接返回原名称
        return baseName;
    }

    /**
     * 将节序号转换为中文序号
     * 例如："1.1" -> "第一节", "1.2" -> "第二节", "2.1" -> "第一节"
     */
    private String convertToChineseOrder(String sectionNumber) {
        if (sectionNumber == null || sectionNumber.trim().isEmpty()) {
            return null;
        }

        try {
            // 支持格式如 "1.1", "1.2", "2.1" 等
            String[] parts = sectionNumber.split("\\.");
            if (parts.length >= 2) {
                int sectionOrder = Integer.parseInt(parts[1]);
                return numberToChinese(sectionOrder) + "节";
            }

            // 如果是纯数字，直接转换
            int order = Integer.parseInt(sectionNumber.trim());
            return numberToChinese(order) + "节";

        } catch (NumberFormatException e) {
            // 如果无法解析，返回null
            return null;
        }
    }

    /**
     * 将数字转换为中文
     * 1 -> 一, 2 -> 二, 3 -> 三, etc.
     */
    private String numberToChinese(int number) {
        if (number < 1 || number > 99) {
            return String.valueOf(number);
        }

        String[] chineseNumbers = {
            "", "一", "二", "三", "四", "五", "六", "七", "八", "九", "十"
        };

        if (number <= 10) {
            return chineseNumbers[number];
        }

        if (number < 20) {
            return "十" + chineseNumbers[number - 10];
        }

        if (number % 10 == 0) {
            return chineseNumbers[number / 10] + "十";
        }

        return chineseNumbers[number / 10] + "十" + chineseNumbers[number % 10];
    }

    /**
     * 解析节序号为整数用于排序（尝试从 "1.2", "第2节", "第二节", "2" 等格式解析）
     */
    private Integer parseSectionOrder(Chapter section) {
        if (section == null) return null;
        String sn = section.getSectionNumber();
        if (sn == null || sn.trim().isEmpty()) return null;
        sn = sn.trim();

        // 如果是带点的格式 "1.2"，取最后一段作为序号
        if (sn.contains(".")) {
            String[] parts = sn.split("\\.");
            String last = parts[parts.length - 1];
            try {
                return Integer.parseInt(last);
            } catch (NumberFormatException ignored) {
            }
        }

        // 提取纯数字
        Matcher m = Pattern.compile("(\\d+)").matcher(sn);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {
            }
        }

        // 支持中文数字，如 "第一节"、"第二节"
        Integer chinese = chineseNumeralToInt(sn);
        if (chinese != null) return chinese;

        return null;
    }

    /**
     * 将常见中文序号转换为整数，例如 "第一节"->1, "第二节"->2, "第十一节"->11
     */
    private Integer chineseNumeralToInt(String text) {
        if (text == null || text.isBlank()) return null;
        // 提取第X部分，如 "第一节" -> "一"
        Matcher m = Pattern.compile("第([一二三四五六七八九十零百千\\d]+)").matcher(text);
        if (m.find()) {
            String numPart = m.group(1);
            return chineseStringToNumber(numPart);
        }
        return null;
    }

    /**
     * 将中文数字字符串转换为整数，支持一到九九
     */
    private Integer chineseStringToNumber(String s) {
        if (s == null || s.isBlank()) return null;
        s = s.trim();
        Map<Character, Integer> map = new HashMap<>() {{
            put('零', 0); put('一', 1); put('二', 2); put('三', 3); put('四', 4);
            put('五', 5); put('六', 6); put('七', 7); put('八', 8); put('九', 9);
        }};
        int result = 0;
        if (s.length() == 1 && map.containsKey(s.charAt(0))) {
            return map.get(s.charAt(0));
        }
        // 处理十、十一、二十等
        if (s.contains("十")) {
            int idx = s.indexOf("十");
            String left = s.substring(0, idx);
            String right = s.substring(idx + 1);
            int leftVal = 0;
            if (!left.isEmpty()) {
                if (left.length() == 1 && map.containsKey(left.charAt(0))) leftVal = map.get(left.charAt(0));
                else return null;
            } else {
                leftVal = 1; // "十" 表示 10
            }
            int rightVal = 0;
            if (!right.isEmpty()) {
                if (right.length() == 1 && map.containsKey(right.charAt(0))) rightVal = map.get(right.charAt(0));
                else return null;
            }
            return leftVal * 10 + rightVal;
        }
        // 纯多位中文数字（按位累加）
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!map.containsKey(c)) return null;
            result = result * 10 + map.get(c);
        }
        return result;
    }

    /**
     * 判断题型是否为单选题
     */
    private boolean isSingleChoice(String rawType) {
        if (rawType == null) {
            return false;
        }
        String type = rawType.trim().toUpperCase();
        return "SINGLE_CHOICE".equals(type) || "CHOICE".equals(type) || "单选题".equals(rawType);
    }
}

