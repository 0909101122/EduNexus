package com.business.integration.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提交答案并获取下一题的请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmitAndNextRequest {
    private String sessionId;
    private String studentId;
    private String questionId;
    private String studentAnswer;
    private Integer answerDuration;
    private String grade;
    private String subject;
}
