package com.business.integration.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.business.integration.common.result.Result;
import com.business.integration.entity.MistakeRecord;
import com.business.integration.vo.MistakeRecordVO;
import com.business.integration.vo.MistakeStatsVO;

import java.util.List;

/**
 * 错题记录服务接口
 */
public interface MistakeRecordService extends IService<MistakeRecord> {

    /**
     * 获取学生错题列表（分页）
     */
    IPage<MistakeRecordVO> getMistakeRecords(String studentId, int page, int pageSize, String subject);

    /**
     * 获取错题统计
     */
    MistakeStatsVO getMistakeStats(String studentId);

    /**
     * 标记错题为已复习
     */
    Result<Void> markAsReviewed(String mistakeId);

    /**
     * 添加或更新错题笔记
     */
    Result<Void> addMistakeNote(String mistakeId, String note);

    /**
     * 记录一个新的错题
     */
    Result<Void> recordMistake(String studentId, String questionId);

    /**
     * 获取错题复习推荐列表（智能排序）
     */
    List<MistakeRecordVO> getMistakeReviewList(String studentId, String subject, int limit);

    /**
     * 更新错题复习结果（答题后调用）
     */
    Result<Void> updateMistakeAfterReview(String mistakeId, boolean isCorrect, int answerDuration);

    /**
     * 检查并重新加入已掌握的错题（遗忘曲线）
     */
    void checkAndReaddMasteredMistakes(String studentId, String subject);

    /**
     * 删除错题记录（物理删除）
     */
    Result<Void> deleteMistake(String mistakeId);
}
