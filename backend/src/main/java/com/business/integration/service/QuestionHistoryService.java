package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 答题历史服务
 *
 * 用于从学生历史作答中提取可复习题目，支撑推荐策略链。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionHistoryService {

    private final StudentAnswerRecordMapper answerRecordMapper;
    private final QuestionMapper questionMapper;

    /**
     * 查询学生最近答对的题目，并按时间倒序返回题目实体。
     *
     * @param studentId   学生ID
     * @param subjectCode 学科代码
     * @param limit       最大数量
     * @param excludes    需要排除的题目ID集合
     */
    public List<Question> getRecentCorrectQuestions(String studentId,
                                                    String subjectCode,
                                                    int limit,
                                                    Set<String> excludes) {
        if (studentId == null || subjectCode == null) {
            return Collections.emptyList();
        }
        List<StudentAnswerRecord> history = answerRecordMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getStudentId, studentId)
                .eq(StudentAnswerRecord::getSubjectCode, subjectCode)
                .eq(StudentAnswerRecord::getIsCorrect, true)
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT " + limit)
        );

        if (history.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> excludeSet = CollectionUtils.isEmpty(excludes) ? Collections.emptySet() : excludes;

        return history.stream()
            .map(StudentAnswerRecord::getQuestionId)
            .filter(id -> id != null && !excludeSet.contains(id))
            .distinct()
            .map(questionMapper::selectById)
            .filter(q -> q != null && q.getDifficultyLevel() != null)
            .collect(Collectors.toList());
    }
}

