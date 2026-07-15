package com.business.integration.enums;

/**
 * 认知自适应引擎 — 学习行为枚举
 *
 * <p>用于统一标记学生作答时的心理/行为状态，支撑后续算法决策。</p>
 */
public enum LearningBehavior {

    // --- 异常/无效区 ---
    GUESSING,        // 盲猜 (极快 + 错/对) -> 拦截/不计分
    WANDERING,       // 游离 (极慢 + 错) -> 提醒/轻微扣分

    // --- 有效学习区 ---
    AUTOMATICITY,    // 自动化 (快 + 对) -> 熟练区，收益递减
    FLOW,            // 心流 (正常 + 对) -> 最佳状态，高收益
    STRUGGLE_GOOD,   // 有效挣扎 (慢 + 对) -> 深度思考，高收益

    // --- 知识盲区 ---
    SLIP,            // 失误 (能力远高于难度 + 错) -> 粗心，不降级
    MISCONCEPTION    // 迷思 (正常/慢 + 错) -> 真正的薄弱点，需回溯
}

