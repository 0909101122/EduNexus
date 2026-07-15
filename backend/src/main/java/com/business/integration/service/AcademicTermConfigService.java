package com.business.integration.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.common.util.SecurityUtils;
import com.business.integration.dto.AcademicTermConfigCreateDTO;
import com.business.integration.dto.AcademicTermConfigQueryDTO;
import com.business.integration.dto.AcademicTermConfigStatusDTO;
import com.business.integration.dto.AcademicTermConfigUpdateDTO;
import com.business.integration.entity.AcademicTermConfig;
import com.business.integration.entity.AcademicTermConfigLog;
import com.business.integration.mapper.AcademicTermConfigLogMapper;
import com.business.integration.mapper.AcademicTermConfigMapper;
import com.business.integration.vo.AcademicTermConfigLogVO;
import com.business.integration.vo.AcademicTermConfigVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 学年/学期配置服务
 */
@Service
@Slf4j
public class AcademicTermConfigService {

    private static final String TERM_UPPER = "上学期";
    private static final String TERM_LOWER = "下学期";
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .build();

    @Autowired
    private AcademicTermConfigMapper configMapper;

    @Autowired
    private AcademicTermConfigLogMapper logMapper;

    /**
     * 分页查询学年/学期配置
     */
    public Page<AcademicTermConfigVO> pageConfigs(AcademicTermConfigQueryDTO queryDTO) {
        int pageNum = Optional.ofNullable(queryDTO.getCurrent()).orElse(1);
        int pageSize = Optional.ofNullable(queryDTO.getSize()).orElse(20);
        Page<AcademicTermConfig> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<AcademicTermConfig> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(queryDTO.getAcademicYear())) {
            wrapper.eq(AcademicTermConfig::getAcademicYear, queryDTO.getAcademicYear().trim());
        }
        if (StrUtil.isNotBlank(queryDTO.getTerm())) {
            wrapper.eq(AcademicTermConfig::getTerm, normalizeTerm(queryDTO.getTerm()));
        }
        if (StrUtil.isNotBlank(queryDTO.getSubject())) {
            wrapper.eq(AcademicTermConfig::getSubject, queryDTO.getSubject().trim());
        }
        if (StrUtil.isNotBlank(queryDTO.getGrade())) {
            wrapper.eq(AcademicTermConfig::getGrade, queryDTO.getGrade().trim());
        }
        if (StrUtil.isNotBlank(queryDTO.getTextbookVersion())) {
            wrapper.eq(AcademicTermConfig::getTextbookVersion, queryDTO.getTextbookVersion().trim());
        }
        if (queryDTO.getEnabled() != null) {
            wrapper.eq(AcademicTermConfig::getIsEnabled, queryDTO.getEnabled());
        }
        wrapper.orderByDesc(AcademicTermConfig::getAcademicYear)
                .orderByAsc(AcademicTermConfig::getTerm)
                .orderByAsc(AcademicTermConfig::getSubject)
                .orderByAsc(AcademicTermConfig::getGrade)
                .orderByAsc(AcademicTermConfig::getTextbookVersion);

        Page<AcademicTermConfig> result = configMapper.selectPage(page, wrapper);
        Page<AcademicTermConfigVO> voPage = new Page<>();
        BeanUtils.copyProperties(result, voPage, "records");
        voPage.setRecords(result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList()));
        return voPage;
    }

    /**
     * 创建配置
     */
    @Transactional(rollbackFor = Exception.class)
    public AcademicTermConfigVO createConfig(AcademicTermConfigCreateDTO dto) {
        validateDateRange(dto.getDefaultStartDate(), dto.getDefaultEndDate());

        AcademicTermConfig entity = new AcademicTermConfig();
        BeanUtils.copyProperties(dto, entity);
        normalizeDimension(entity);
        entity.setGlobalOffsetDays(Optional.ofNullable(entity.getGlobalOffsetDays()).orElse(0));
        entity.setIsEnabled(Optional.ofNullable(dto.getIsEnabled()).orElse(Boolean.TRUE));

        if (Boolean.TRUE.equals(entity.getIsEnabled())) {
            ensureNoActiveConflict(null, entity);
        }
        configMapper.insert(entity);
        recordLog("CREATE", null, entity);

        return convertToVO(entity);
    }

    /**
     * 更新配置
     */
    @Transactional(rollbackFor = Exception.class)
    public AcademicTermConfigVO updateConfig(AcademicTermConfigUpdateDTO dto) {
        if (StrUtil.isBlank(dto.getId())) {
            throw new BusinessException("配置ID不能为空");
        }
        AcademicTermConfig exist = configMapper.selectById(dto.getId());
        if (exist == null) {
            throw new BusinessException("配置不存在");
        }

        validateDateRange(dto.getDefaultStartDate(), dto.getDefaultEndDate());

        AcademicTermConfig before = new AcademicTermConfig();
        BeanUtils.copyProperties(exist, before);

        BeanUtils.copyProperties(dto, exist, "isEnabled");
        normalizeDimension(exist);
        exist.setGlobalOffsetDays(Optional.ofNullable(exist.getGlobalOffsetDays()).orElse(0));

        if (Boolean.TRUE.equals(exist.getIsEnabled())) {
            ensureNoActiveConflict(exist.getId(), exist);
        }

        configMapper.updateById(exist);
        recordLog("UPDATE", before, exist);

        return convertToVO(exist);
    }

    /**
     * 切换启用状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(String id, AcademicTermConfigStatusDTO statusDTO) {
        AcademicTermConfig exist = configMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException("配置不存在");
        }

        boolean targetEnable = Boolean.TRUE.equals(statusDTO.getEnable());
        if (Boolean.TRUE.equals(exist.getIsEnabled()) == targetEnable) {
            return;
        }

        AcademicTermConfig before = new AcademicTermConfig();
        BeanUtils.copyProperties(exist, before);

        if (targetEnable) {
            ensureNoActiveConflict(exist.getId(), exist);
        }

        exist.setIsEnabled(targetEnable);
        configMapper.updateById(exist);

        recordLog(targetEnable ? "ENABLE" : "DISABLE", before, exist);
    }

    /**
     * 查看配置详情
     */
    public AcademicTermConfigVO getDetail(String id) {
        AcademicTermConfig exist = configMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException("配置不存在");
        }
        return convertToVO(exist);
    }

    /**
     * 查询配置操作日志
     */
    public List<AcademicTermConfigLogVO> listLogs(String configId, Integer limit) {
        if (StrUtil.isBlank(configId)) {
            throw new BusinessException("配置ID不能为空");
        }
        int size = Optional.ofNullable(limit).orElse(20);
        size = Math.min(Math.max(size, 1), 100);

        LambdaQueryWrapper<AcademicTermConfigLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AcademicTermConfigLog::getConfigId, configId)
                .orderByDesc(AcademicTermConfigLog::getCreatedTime)
                .last("LIMIT " + size);

        List<AcademicTermConfigLog> logs = logMapper.selectList(wrapper);
        return logs.stream().map(log -> {
            AcademicTermConfigLogVO vo = new AcademicTermConfigLogVO();
            BeanUtils.copyProperties(log, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 根据维度获取启用中的配置
     */
    public AcademicTermConfig getActiveConfig(String academicYear, String term,
                                              String subject, String grade, String textbookVersion) {
        LambdaQueryWrapper<AcademicTermConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AcademicTermConfig::getAcademicYear, academicYear)
                .eq(AcademicTermConfig::getTerm, normalizeTerm(term))
                .eq(AcademicTermConfig::getSubject, subject)
                .eq(AcademicTermConfig::getGrade, grade)
                .eq(AcademicTermConfig::getTextbookVersion, textbookVersion)
                .eq(AcademicTermConfig::getIsEnabled, true);
        return configMapper.selectOne(wrapper);
    }

    private void validateDateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new BusinessException("起止日期不能为空");
        }
        if (end.isBefore(start)) {
            throw new BusinessException("结束日期必须大于或等于开始日期");
        }
    }

    private void normalizeDimension(AcademicTermConfig config) {
        config.setAcademicYear(config.getAcademicYear().trim());
        config.setTerm(normalizeTerm(config.getTerm()));
        config.setSubject(config.getSubject().trim());
        config.setGrade(config.getGrade().trim());
        config.setTextbookVersion(config.getTextbookVersion().trim());
    }

    private String normalizeTerm(String term) {
        if (term == null) {
            throw new BusinessException("学期不能为空");
        }
        String value = term.trim();
        if (TERM_UPPER.equals(value) || "UPPER".equalsIgnoreCase(value)) {
            return TERM_UPPER;
        }
        if (TERM_LOWER.equals(value) || "LOWER".equalsIgnoreCase(value)) {
            return TERM_LOWER;
        }
        throw new BusinessException("学期只能是上学期或下学期");
    }

    private void ensureNoActiveConflict(String currentId, AcademicTermConfig config) {
        LambdaQueryWrapper<AcademicTermConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AcademicTermConfig::getAcademicYear, config.getAcademicYear())
                .eq(AcademicTermConfig::getTerm, config.getTerm())
                .eq(AcademicTermConfig::getSubject, config.getSubject())
                .eq(AcademicTermConfig::getGrade, config.getGrade())
                .eq(AcademicTermConfig::getTextbookVersion, config.getTextbookVersion())
                .eq(AcademicTermConfig::getIsEnabled, true);
        if (StrUtil.isNotBlank(currentId)) {
            wrapper.ne(AcademicTermConfig::getId, currentId);
        }
        AcademicTermConfig active = configMapper.selectOne(wrapper);
        if (active != null) {
            boolean overlap = !(config.getDefaultEndDate().isBefore(active.getDefaultStartDate())
                    || config.getDefaultStartDate().isAfter(active.getDefaultEndDate()));
            if (overlap) {
                throw new BusinessException(String.format("已有启用配置：%s %s %s（%s ~ %s）",
                        active.getAcademicYear(),
                        active.getTerm(),
                        active.getTextbookVersion(),
                        active.getDefaultStartDate(),
                        active.getDefaultEndDate()));
            } else {
                throw new BusinessException("同一维度仅允许存在一条启用记录，请先禁用当前启用配置");
            }
        }
    }

    private void recordLog(String operationType, AcademicTermConfig before, AcademicTermConfig after) {
        AcademicTermConfigLog logEntity = new AcademicTermConfigLog();
        String configId = after != null ? after.getId() : (before != null ? before.getId() : null);
        logEntity.setConfigId(configId);
        logEntity.setOperationType(operationType);
        String operatorId = SecurityUtils.getCurrentUserId();
        logEntity.setOperatorId(operatorId);
        logEntity.setOperatorName(operatorId);
        JsonNode beforeNode = before == null ? null : OBJECT_MAPPER.valueToTree(before);
        JsonNode afterNode = after == null ? null : OBJECT_MAPPER.valueToTree(after);
        logEntity.setBeforePayload(beforeNode);
        logEntity.setAfterPayload(afterNode);
        logMapper.insert(logEntity);
    }

    private AcademicTermConfigVO convertToVO(AcademicTermConfig entity) {
        AcademicTermConfigVO vo = new AcademicTermConfigVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}

