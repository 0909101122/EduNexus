package com.business.integration.service;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 学科解析器
 * <p>
 * 负责将前端传入的 subject、questionType 等混合字段统一转换为：
 * <ul>
 *     <li>subjectCode：math/chinese/english</li>
 *     <li>displayName：数学/语文/英语</li>
 * </ul>
 * 并提供日志友好的输出，避免各层各自转换导致语义不一致。
 */
@Component
public class SubjectResolver {

    private static final SubjectInfo DEFAULT = new SubjectInfo("math", "数学");

    private final Map<String, SubjectInfo> aliasMap = new HashMap<>();

    public SubjectResolver() {
        register("math", "数学", Set.of(
            "math", "mathematics", "m", "数学", "数", "math_choice", "math_fill",
            "suanfa", "algorithm", "logic", "数理"
        ));

        register("chinese", "语文", Set.of(
            "chinese", "cn", "语文", "语", "language", "literature", "cn_reading",
            "ch_read", "ch_write"
        ));

        register("english", "英语", Set.of(
            "english", "en", "英语", "外语", "english_reading", "eng",
            "esl", "language_en"
        ));
    }

    /**
     * 解析原始输入，返回学科信息。
     */
    public SubjectInfo resolve(String rawSubject) {
        if (!StringUtils.hasText(rawSubject)) {
            return DEFAULT;
        }
        String normalized = normalize(rawSubject);
        return aliasMap.getOrDefault(normalized, DEFAULT);
    }

    /**
     * 解析并返回学科 code。
     */
    public String resolveCode(String rawSubject) {
        return resolve(rawSubject).code();
    }

    /**
     * 解析并返回显示名称（中文）。
     */
    public String resolveDisplayName(String rawSubject) {
        return resolve(rawSubject).displayName();
    }

    /**
     * 根据 code 获取中文名称。
     */
    public String codeToDisplay(String subjectCode) {
        if (!StringUtils.hasText(subjectCode)) {
            return DEFAULT.displayName();
        }
        SubjectInfo info = aliasMap.get(normalize(subjectCode));
        return info != null ? info.displayName() : DEFAULT.displayName();
    }

    private void register(String code, String displayName, Set<String> aliases) {
        SubjectInfo info = new SubjectInfo(code.toLowerCase(Locale.ROOT), displayName);
        aliasMap.put(normalize(code), info);
        aliasMap.put(normalize(displayName), info);
        for (String alias : aliases) {
            aliasMap.put(normalize(alias), info);
        }
    }

    private String normalize(String value) {
        return value == null
            ? ""
            : value.trim()
                   .toLowerCase(Locale.ROOT)
                   .replaceAll("[^a-z\u4e00-\u9fa5]", "");
    }

    /**
     * 学科信息结构。
     */
    public record SubjectInfo(String code, String displayName) { }
}

