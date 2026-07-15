package com.business.integration.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.business.integration.entity.ExamResult;
import com.business.integration.mapper.ExamResultMapper;
import com.business.integration.service.ExamResultService;
import org.springframework.stereotype.Service;

/**
 * 考试结果服务实现
 */
@Service
public class ExamResultServiceImpl extends ServiceImpl<ExamResultMapper, ExamResult>
    implements ExamResultService {
}
