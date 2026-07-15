package com.business.integration.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 年级比较工具类
 * 用于比较年级顺序，验证知识点依赖关系的年级顺序是否正确
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Component
@Slf4j
public class GradeComparator {
    
    /**
     * 年级顺序定义
     */
    private static final String[] GRADE_ORDER = {
        "一年级", "二年级", "三年级", "四年级", "五年级", "六年级",
        "初一", "初二", "初三", "高一", "高二", "高三"
    };
    
    /**
     * 比较两个年级的顺序
     * 
     * @param grade1 年级1
     * @param grade2 年级2
     * @return 负数（grade1 < grade2）、0（相等）、正数（grade1 > grade2）
     */
    public int compareGrade(String grade1, String grade2) {
        if (grade1 == null && grade2 == null) return 0;
        if (grade1 == null) return 1;
        if (grade2 == null) return -1;
        
        int idx1 = -1, idx2 = -1;
        for (int i = 0; i < GRADE_ORDER.length; i++) {
            if (GRADE_ORDER[i].equals(grade1)) idx1 = i;
            if (GRADE_ORDER[i].equals(grade2)) idx2 = i;
        }
        
        if (idx1 == -1 && idx2 == -1) return grade1.compareTo(grade2);
        if (idx1 == -1) return 1;
        if (idx2 == -1) return -1;
        
        return Integer.compare(idx1, idx2);
    }
    
    /**
     * 验证年级顺序是否有效
     * 前置知识点（依赖知识点）的年级必须 ≤ 后续知识点（源知识点）的年级
     * 
     * @param sourceGrade 源知识点年级（后续知识点）
     * @param targetGrade 依赖知识点年级（前置知识点）
     * @return true（有效）或 false（无效）
     */
    public boolean isGradeOrderValid(String sourceGrade, String targetGrade) {
        if (sourceGrade == null || targetGrade == null) {
            log.warn("年级为空，无法验证: sourceGrade={}, targetGrade={}", sourceGrade, targetGrade);
            return false;
        }
        
        int compare = compareGrade(targetGrade, sourceGrade);
        boolean valid = compare <= 0; // 依赖知识点年级 <= 源知识点年级
        
        if (!valid) {
            log.warn("年级顺序无效: 源知识点年级（{}）不能依赖更高年级（{}）的知识点", sourceGrade, targetGrade);
        }
        
        return valid;
    }
}

