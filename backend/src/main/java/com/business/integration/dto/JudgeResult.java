package com.business.integration.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 判卷结果
 * 
 * @author Business Integration Team
 * @since 2025-10-28
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class JudgeResult {
    
    /**
     * 是否正确
     */
    private boolean correct;
    
    /**
     * 得分（0.0-1.0）
     */
    private double score;
    
    /**
     * 判卷理由
     */
    private String reason;
    
    /**
     * 改进建议（如果答错）
     */
    private String suggestion;
    
    /**
     * 错误详情（计算题、填空题等）
     */
    private List<String> errors;
    
    /**
     * 构造完全正确的结果
     */
    public static JudgeResult success() {
        return new JudgeResult(true, 1.0, "回答正确", null, null);
    }
    
    /**
     * 构造完全错误的结果
     */
    public static JudgeResult fail(String reason) {
        return new JudgeResult(false, 0.0, reason, null, null);
    }
    
    /**
     * 构造部分正确的结果
     */
    public static JudgeResult partial(double score, String reason, List<String> errors) {
        return new JudgeResult(false, score, reason, null, errors);
    }
}

