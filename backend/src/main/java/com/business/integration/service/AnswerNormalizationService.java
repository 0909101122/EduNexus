package com.business.integration.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.business.integration.entity.Question;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 答案标准化服务
 * 
 * 负责：
 * 1. 分析题型，决定判卷策略
 * 2. 标准化答案（去除空格、统一格式）
 * 3. 提取答案元数据（用于快速判卷）
 * 
 * @author Business Integration Team
 * @since 2025-10-28
 */
@Service
@Slf4j
public class AnswerNormalizationService {
    
    /**
     * 单位映射表（中文 -> 英文缩写）
     */
    private static final Map<String, Set<String>> UNIT_MAP;
    
    static {
        Map<String, Set<String>> map = new HashMap<>();
        map.put("秒", Set.of("秒", "s", "S", "sec"));
        map.put("小时", Set.of("小时", "h", "H", "hour", "时"));
        map.put("分钟", Set.of("分钟", "min", "MIN", "分"));
        map.put("天", Set.of("天", "d", "D", "day"));
        map.put("吨", Set.of("吨", "t", "T", "ton"));
        map.put("千克", Set.of("千克", "kg", "KG", "公斤"));
        map.put("克", Set.of("克", "g", "G", "gram"));
        map.put("米", Set.of("米", "m", "M", "meter"));
        map.put("分米", Set.of("分米", "dm", "DM"));
        map.put("厘米", Set.of("厘米", "cm", "CM"));
        map.put("毫米", Set.of("毫米", "mm", "MM"));
        UNIT_MAP = Collections.unmodifiableMap(map);
    }
    
    /**
     * 分析题型，决定判卷策略
     */
    public String analyzeJudgeStrategy(Question question) {
        String questionType = normalizeQuestionType(question.getQuestionType());
        
        if ("判断题".equals(questionType) || "选择题".equals(questionType)) {
            return "EXACT";  // 精确匹配
        }
        
        if ("计算题".equals(questionType) || "填空题".equals(questionType) || "应用题".equals(questionType)) {
            return "RULE";   // 规则引擎
        }
        
        // 解答题、简答题等
        return "AI";  // AI判卷
    }
    
    /**
     * 标准化答案
     */
    public String normalizeAnswer(String answer, String questionType) {
        String normalizedType = normalizeQuestionType(questionType);
        
        if (answer == null || answer.isEmpty()) {
            return "";
        }
        
        // 1. 移除空格
        String normalized = answer.replaceAll("\\s+", "");
        
        // 2. 统一标点符号
        normalized = normalized.replaceAll("[，,、;；]", ",");
        
        // 3. 判断题特殊处理
        if ("判断题".equals(normalizedType)) {
            if (normalized.matches("(?i)(正确|对|√|✓|TRUE|T|是)")) {
                return "正确";
            }
            if (normalized.matches("(?i)(错误|错|×|✗|FALSE|F|否)")) {
                return "错误";
            }
        }
        
        // 4. 选择题特殊处理（统一为大写字母）
        if ("选择题".equals(normalizedType)) {
            // ⭐ 修复：改为匹配一个或多个字母，并统一转换为大写
            normalized = normalized.toUpperCase();
            // 移除非字母字符（数字、符号等）
            normalized = normalized.replaceAll("[^A-Z]", "");
            if (!normalized.isEmpty()) {
                return normalized;
            }
        }
        
        return normalized;
    }
    
    /**
     * 提取答案元数据
     */
    public String extractAnswerMeta(Question question) {
        JSONObject meta = new JSONObject();
        String questionType = normalizeQuestionType(question.getQuestionType());
        String answer = question.getCorrectAnswer();
        
        if (answer == null || answer.isEmpty()) {
            return null;
        }
        
        // 计算题、填空题、应用题：分割多个答案
        if ("计算题".equals(questionType) || "填空题".equals(questionType) || "应用题".equals(questionType)) {
            String[] answers = parseAnswers(answer);
            
            JSONArray answersArray = new JSONArray();
            for (String ans : answers) {
                answersArray.add(ans.trim());
            }
            
            meta.set("type", questionType);
            meta.set("answers", answersArray);
            meta.set("count", answers.length);
            
            return meta.toString();
        }
        
        return null;
    }
    
    /**
     * 提取答案单位
     */
    public String extractUnit(String answer) {
        if (answer == null || answer.isEmpty()) {
            return null;
        }
        
        // 匹配常见单位
        for (Map.Entry<String, Set<String>> entry : UNIT_MAP.entrySet()) {
            for (String unit : entry.getValue()) {
                if (answer.contains(unit)) {
                    return entry.getKey();  // 返回标准单位名称
                }
            }
        }
        
        return null;
    }
    
    /**
     * 解析答案（支持多种分隔符）
     */
    public String[] parseAnswers(String answer) {
        if (answer == null || answer.isEmpty()) {
            return new String[0];
        }
        
        // ⭐ 统一分隔符：逗号、空格、换行、分号等
        // 支持用空格分隔（如"3 百"）或逗号分隔（如"3，百"）
        String normalized = answer.replaceAll("[，,\\n\\r;；\\s]+", ",");
        String[] parts = normalized.split(",");
        
        // 过滤空字符串
        return Arrays.stream(parts)
                     .map(String::trim)
                     .filter(s -> !s.isEmpty())
                     .toArray(String[]::new);
    }
    
    /**
     * 判断两个答案是否等价（考虑单位）
     */
    public boolean isEquivalent(String answer1, String answer2) {
        if (answer1 == null || answer2 == null) {
            return false;
        }
        
        // 直接相等
        if (answer1.equalsIgnoreCase(answer2)) {
            return true;
        }
        
        // 单位等价
        for (Set<String> units : UNIT_MAP.values()) {
            if (units.contains(answer1.toLowerCase()) && units.contains(answer2.toLowerCase())) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 获取单位映射表
     */
    public Map<String, Set<String>> getUnitMap() {
        return UNIT_MAP;
    }

    /**
     * ⭐ 去除所有标点符号，只保留数字和中文字符
     * 用于多部分答案的判卷（如"3百"、"3 百"、"3，百"都判为正确）
     * 
     * @param answer 原始答案
     * @return 清理后的答案
     */
    public String removeAllPunctuation(String answer) {
        if (answer == null || answer.isEmpty()) {
            return "";
        }
        // 保留：数字(0-9)、中文字符(\u4e00-\u9fff)、英文字母(a-zA-Z)
        // 移除：所有标点、空格等符号
        return answer.replaceAll("[^\\u4e00-\\u9fff0-9a-zA-Z]", "").trim();
    }
    
    // ========== 填空题类型分析 ==========
    
    /**
     * 分析填空题的类型（根据标准答案）
     * 
     * @param correctAnswer 标准答案（如："西，南，西北，西南"）
     * @param answerUnit 答案单位（如："米,分米,厘米"）
     * @return 填空题类型：SIMPLE_BLANK/UNIT_BLANK/MULTI_BLANK/MIXED_BLANK
     */
    public String analyzeFillBlankType(String correctAnswer, String answerUnit) {
        if (correctAnswer == null || correctAnswer.isEmpty()) {
            return "SIMPLE_BLANK";
        }
        
        // 统计逗号个数
        int commaCount = correctAnswer.split("，").length - 1;
        
        // 检查是否包含单位关键词
        boolean hasUnit = containsUnitKeyword(correctAnswer);
        
        if (commaCount == 0 && !hasUnit) {
            return "SIMPLE_BLANK";      // 简单填空
        } else if (commaCount == 0 && hasUnit) {
            return "UNIT_BLANK";        // 单位填空
        } else if (commaCount > 0 && !hasUnit) {
            return "MULTI_BLANK";       // 多部分填空
        } else {
            return "MIXED_BLANK";       // 混合填空
        }
    }
    
    /**
     * 检查是否包含单位关键词
     */
    private boolean containsUnitKeyword(String text) {
        String[] unitKeywords = {
            // 时间单位
            "秒", "分", "小时", "天", "周", "月", "年",
            // 长度单位
            "米", "厘米", "分米", "毫米", "千米", "里",
            // 重量单位
            "克", "千克", "斤", "两", "吨", "磅",
            // 货币单位
            "元", "角", "分", "圆",
            // 体积单位
            "毫升", "升", "立方米", "立方厘米",
            // 温度单位
            "摄氏度", "华氏度", "开尔文"
        };
        
        for (String keyword : unitKeywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 将内部题型编码统一映射为中文题型，便于判卷与标准化逻辑复用
     * 例如：SINGLE_CHOICE/MULTIPLE_CHOICE -> 选择题，TRUE_FALSE/JUDGE -> 判断题 等
     */
    private String normalizeQuestionType(String questionType) {
        if (questionType == null || questionType.isEmpty()) {
            return "";
        }
        String upper = questionType.toUpperCase();
        switch (upper) {
            case "SINGLE_CHOICE":
            case "MULTIPLE_CHOICE":
            case "CHOICE":
                return "选择题";
            case "TRUE_FALSE":
            case "JUDGE":
            case "BOOLEAN":
                return "判断题";
            case "CALCULATION":
            case "CALCULATE":
                return "计算题";
            case "APPLICATION":
            case "WORD_PROBLEM":
                return "应用题";
            case "FILL_IN_BLANK":
            case "FILL_BLANK":
                return "填空题";
            case "SHORT_ANSWER":
            case "EXPLANATION":
            case "SOLVING":
            case "ESSAY":
                return "解答题";
            default:
                // 如果本身已经是中文题型，直接返回
                return questionType;
        }
    }
    
    /**
     * 从题目中提取填空提示（多部分填空）
     * 
     * 原理：题目中每个 （） 对应一个空，我们提取每个空的前后文本作为提示
     * 
     * 例子：
     * 输入: "东对（），（）对北。东南对（），东北对（）。"
     * 输出: [
     *   {"index": 0, "hint": "东对（___）", "type": "text"},
     *   {"index": 1, "hint": "（___）对北", "type": "text"},
     *   {"index": 2, "hint": "东南对（___）", "type": "text"},
     *   {"index": 3, "hint": "东北对（___）", "type": "text"}
     * ]
     * 
     * @param questionContent 题目内容
     * @param blankCount 空的个数
     * @return JSON 字符串数组，每个元素是一个空的提示对象
     */
    public String extractFillBlankHints(String questionContent, int blankCount) {
        if (questionContent == null || blankCount == 0) {
            return "[]";
        }
        
        StringBuilder json = new StringBuilder("[");
        
        // 简单处理：按 （） 位置拆分
        // 这是一个基础实现，可以根据需要改进正则表达式
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("（）");
        java.util.regex.Matcher matcher = pattern.matcher(questionContent);
        
        java.util.List<Integer> positions = new java.util.ArrayList<>();
        while (matcher.find()) {
            positions.add(matcher.start());
        }
        
        // 如果找不到足够的（），则简单标记
        if (positions.size() < blankCount) {
            // 降级处理：只显示空号提示
            for (int i = 0; i < blankCount; i++) {
                if (i > 0) json.append(",");
                json.append("{\"index\":").append(i)
                    .append(",\"hint\":\"第").append(i + 1).append("空\"")
                    .append(",\"type\":\"text\"}");
            }
            json.append("]");
            return json.toString();
        }
        
        // 提取每个空的前后文本作为提示
        for (int i = 0; i < blankCount; i++) {
            if (i > 0) json.append(",");
            
            int pos = positions.get(i);
            int contextLength = 10;  // 前后各取10个字符
            
            int startPos = Math.max(0, pos - contextLength);
            int endPos = Math.min(questionContent.length(), pos + 2 + contextLength);
            
            String hint = questionContent.substring(startPos, endPos)
                .replace("（）", "（___）");  // 用下划线表示空
            
            json.append("{\"index\":").append(i)
                .append(",\"hint\":\"").append(escapeJson(hint)).append("\"")
                .append(",\"type\":\"text\"}");
        }
        
        json.append("]");
        return json.toString();
    }
    
    /**
     * 转义 JSON 字符串中的特殊字符
     */
    private String escapeJson(String text) {
        if (text == null) return "";
        return text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
    }
    
    /**
     * 生成填空题元数据（fillBlankMeta JSON）
     * 
     * @param fillBlankType 填空题类型（SIMPLE_BLANK/UNIT_BLANK/MULTI_BLANK/MIXED_BLANK）
     * @param questionContent 题目内容
     * @param correctAnswer 标准答案
     * @param answerUnit 答案单位（逗号分隔，如 "秒,分,小时"）
     * @return JSON 字符串
     */
    public String generateFillBlankMeta(String fillBlankType, String questionContent, 
                                       String correctAnswer, String answerUnit) {
        if (fillBlankType == null || fillBlankType.isEmpty()) {
            return "{}";
        }
        
        switch (fillBlankType) {
            case "SIMPLE_BLANK":
                return generateSimpleMeta();
                
            case "UNIT_BLANK":
                return generateUnitMeta(answerUnit);
                
            case "MULTI_BLANK":
                return generateMultiMeta(questionContent, correctAnswer);
                
            case "MIXED_BLANK":
                return generateMixedMeta(questionContent, correctAnswer, answerUnit);
                
            default:
                return "{}";
        }
    }
    
    /**
     * 简单填空元数据
     */
    private String generateSimpleMeta() {
        return "{\"count\":1,\"type\":\"simple\"}";
    }
    
    /**
     * 单位填空元数据
     * 
     * 示例：
     * {
     *   "count": 1,
     *   "type": "unit",
     *   "numberType": "number",
     *   "unitOptions": ["秒", "分", "小时"]
     * }
     */
    private String generateUnitMeta(String answerUnit) {
        StringBuilder json = new StringBuilder("{\"count\":1,\"type\":\"unit\",\"numberType\":\"number\"");
        
        if (answerUnit != null && !answerUnit.isEmpty()) {
            json.append(",\"unitOptions\":[");
            String[] units = answerUnit.split("[,，]");
            for (int i = 0; i < units.length; i++) {
                if (i > 0) json.append(",");
                json.append("\"").append(units[i].trim()).append("\"");
            }
            json.append("]");
        }
        
        json.append("}");
        return json.toString();
    }
    
    /**
     * 多部分填空元数据
     * 
     * 示例：
     * {
     *   "count": 4,
     *   "type": "multi",
     *   "parts": [
     *     {"index": 0, "hint": "东对（___）", "type": "text"},
     *     {"index": 1, "hint": "（___）对北", "type": "text"},
     *     ...
     *   ]
     * }
     */
    private String generateMultiMeta(String questionContent, String correctAnswer) {
        int blankCount = correctAnswer.split("，").length;
        String hintsJson = extractFillBlankHints(questionContent, blankCount);
        
        return "{\"count\":" + blankCount + ",\"type\":\"multi\",\"parts\":" + hintsJson + "}";
    }
    
    /**
     * 混合填空元数据
     * 
     * 示例：
     * {
     *   "count": 3,
     *   "type": "mixed",
     *   "parts": [
     *     {"index": 0, "label": "第1空（数字）", "type": "number"},
     *     {"index": 1, "label": "第2空（单位）", "type": "unit", "unitOptions": ["秒", "分"]},
     *     {"index": 2, "label": "第3空（数字）", "type": "number"}
     *   ]
     * }
     */
    private String generateMixedMeta(String questionContent, String correctAnswer, String answerUnit) {
        String[] answers = correctAnswer.split("，");
        int blankCount = answers.length;
        
        StringBuilder json = new StringBuilder("{\"count\":" + blankCount + ",\"type\":\"mixed\",\"parts\":[");
        
        for (int i = 0; i < blankCount; i++) {
            if (i > 0) json.append(",");
            
            String answer = answers[i].trim();
            boolean isUnit = containsUnitKeyword(answer);
            
            json.append("{\"index\":").append(i)
                .append(",\"label\":\"第").append(i + 1).append("空\",");
            
            if (isUnit) {
                // 这部分是单位
                json.append("\"type\":\"unit\",\"unitOptions\":[");
                if (answerUnit != null && !answerUnit.isEmpty()) {
                    String[] units = answerUnit.split("[,，]");
                    for (int j = 0; j < units.length; j++) {
                        if (j > 0) json.append(",");
                        json.append("\"").append(units[j].trim()).append("\"");
                    }
                }
                json.append("]");
            } else {
                // 这部分是数字或其他
                json.append("\"type\":\"number\"");
            }
            
            json.append("}");
        }
        
        json.append("]}");
        return json.toString();
    }
}

