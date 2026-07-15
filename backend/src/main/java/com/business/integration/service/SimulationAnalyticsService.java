package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.simulation.SimulationHistoryItem;
import com.business.integration.dto.simulation.SimulationHistoryResponse;
import com.business.integration.dto.simulation.SimulationTrendPoint;
import com.business.integration.dto.simulation.SimulationWeakKnowledgePointVO;
import com.business.integration.dto.simulation.SimulationWeakPointAggregation;
import com.business.integration.entity.SimulationReport;
import com.business.integration.mapper.SimulationReportMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 模拟考试报表 & 分析服务
 */
@Slf4j
@Service
public class SimulationAnalyticsService {

    private static final long MAX_PAGE_SIZE = 50;
    private static final int MAX_TREND_LIMIT = 30;
    private static final int MAX_WEAK_POINT_LIMIT = 10;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    @Autowired
    private SimulationReportMapper simulationReportMapper;

    @Autowired
    private StudentAnswerRecordMapper studentAnswerRecordMapper;

    @Autowired
    private SubjectResolver subjectResolver;

    /**
     * 查询模拟考试历史记录
     */
    public SimulationHistoryResponse getHistory(String studentId, String mode, long page, long pageSize) {
        if (!StringUtils.hasText(studentId)) {
            throw new BusinessException("studentId 不能为空");
        }
        long current = Math.max(page, 1);
        long size = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);

        Page<SimulationReport> queryPage = new Page<>(current, size);
        LambdaQueryWrapper<SimulationReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SimulationReport::getStudentId, studentId);
        if (StringUtils.hasText(mode)) {
            wrapper.eq(SimulationReport::getMode, mode);
        }
        wrapper.orderByDesc(SimulationReport::getSubmittedAt);

        Page<SimulationReport> result = simulationReportMapper.selectPage(queryPage, wrapper);

        SimulationHistoryResponse response = new SimulationHistoryResponse();
        response.setRecords(result.getRecords().stream().map(this::toHistoryItem).collect(Collectors.toList()));
        response.setTotal(result.getTotal());
        response.setPage(result.getCurrent());
        response.setPageSize(result.getSize());
        return response;
    }

    /**
     * 成绩趋势（按提交时间排序）
     */
    public List<SimulationTrendPoint> getTrend(String studentId, String mode, int limit) {
        if (!StringUtils.hasText(studentId)) {
            throw new BusinessException("studentId 不能为空");
        }
        int sanitizedLimit = Math.min(Math.max(limit, 1), MAX_TREND_LIMIT);

        Page<SimulationReport> queryPage = new Page<>(1, sanitizedLimit);
        LambdaQueryWrapper<SimulationReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SimulationReport::getStudentId, studentId);
        if (StringUtils.hasText(mode)) {
            wrapper.eq(SimulationReport::getMode, mode);
        }
        wrapper.orderByDesc(SimulationReport::getSubmittedAt);

        Page<SimulationReport> result = simulationReportMapper.selectPage(queryPage, wrapper);
        List<SimulationTrendPoint> points = result.getRecords().stream()
            .map(this::toTrendPoint)
            .collect(Collectors.toList());
        Collections.reverse(points);
        return points;
    }

    /**
     * 薄弱知识点 TOP N
     */
    public List<SimulationWeakKnowledgePointVO> getWeakKnowledgePoints(
        String studentId,
        String subject,
        String mode,
        int limit
    ) {
        if (!StringUtils.hasText(studentId)) {
            throw new BusinessException("studentId 不能为空");
        }
        int sanitizedLimit = Math.min(Math.max(limit, 1), MAX_WEAK_POINT_LIMIT);

        SubjectResolver.SubjectInfo subjectInfo = null;
        if (StringUtils.hasText(subject)) {
            subjectInfo = subjectResolver.resolve(subject);
        }

        List<SimulationWeakPointAggregation> aggregations = studentAnswerRecordMapper.selectSimulationWeakPoints(
            studentId,
            subjectInfo != null ? subjectInfo.code() : null,
            mode,
            sanitizedLimit
        );

        if (CollectionUtils.isEmpty(aggregations)) {
            return Collections.emptyList();
        }

        SubjectResolver.SubjectInfo finalSubjectInfo = subjectInfo;
        return aggregations.stream()
            .map(item -> toWeakPointVO(item, finalSubjectInfo))
            .collect(Collectors.toList());
    }

    private SimulationHistoryItem toHistoryItem(SimulationReport report) {
        SimulationHistoryItem item = new SimulationHistoryItem();
        item.setSessionId(report.getSessionId());
        item.setMode(report.getMode());
        item.setSimulationType(report.getSimulationType());
        item.setScore(report.getScore());
        item.setDurationSeconds(report.getDurationSeconds());
        item.setAccuracyD2(toDouble(report.getAccuracyD2()));
        item.setAccuracyD3(toDouble(report.getAccuracyD3()));
        item.setAccuracyD4(toDouble(report.getAccuracyD4()));
        item.setAccuracyD5(toDouble(report.getAccuracyD5()));
        item.setSubmittedAt(report.getSubmittedAt() != null ? report.getSubmittedAt().format(DATE_TIME_FORMATTER) : null);
        return item;
    }

    private SimulationTrendPoint toTrendPoint(SimulationReport report) {
        SimulationTrendPoint point = new SimulationTrendPoint();
        point.setMode(report.getMode());
        point.setSimulationType(report.getSimulationType());
        point.setScore(report.getScore());
        point.setDurationSeconds(report.getDurationSeconds());
        point.setSubmittedAt(report.getSubmittedAt() != null ? report.getSubmittedAt().format(DATE_TIME_FORMATTER) : null);
        return point;
    }

    private SimulationWeakKnowledgePointVO toWeakPointVO(
        SimulationWeakPointAggregation aggregation,
        SubjectResolver.SubjectInfo fallbackSubject
    ) {
        SimulationWeakKnowledgePointVO vo = new SimulationWeakKnowledgePointVO();
        vo.setKnowledgePoint(
            StringUtils.hasText(aggregation.getKnowledgePoint())
                ? aggregation.getKnowledgePoint()
                : "未标记知识点"
        );
        vo.setTotalCount(Optional.ofNullable(aggregation.getTotalCount()).orElse(0));
        vo.setWrongCount(Optional.ofNullable(aggregation.getWrongCount()).orElse(0));

        int total = vo.getTotalCount();
        int correct = Optional.ofNullable(aggregation.getCorrectCount()).orElse(total - vo.getWrongCount());
        if (total > 0) {
            double accuracy = (double) Math.max(0, correct) / total;
            vo.setAccuracy(roundDouble(accuracy));
        } else {
            vo.setAccuracy(0d);
        }

        SubjectResolver.SubjectInfo resolvedSubject = null;
        if (StringUtils.hasText(aggregation.getSubjectCode())) {
            resolvedSubject = subjectResolver.resolve(aggregation.getSubjectCode());
        } else if (StringUtils.hasText(aggregation.getSubjectDisplay())) {
            resolvedSubject = subjectResolver.resolve(aggregation.getSubjectDisplay());
        } else if (fallbackSubject != null) {
            resolvedSubject = fallbackSubject;
        }

        if (resolvedSubject != null) {
            vo.setSubjectCode(resolvedSubject.code());
            vo.setSubjectDisplay(resolvedSubject.displayName());
        }

        return vo;
    }

    private Double toDouble(BigDecimal value) {
        return value != null ? value.doubleValue() : null;
    }

    private double roundDouble(double value) {
        return BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .doubleValue();
    }
}

