package com.business.integration.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 题目分析提示词服务
 *
 * 为 AI 提供优化的提示词（Prompt），帮助 AI 正确理解和处理：
 * - Markdown 格式的题目文本
 * - 本地存储的图片引用（URL）
 * - 题目与选项的关系
 * - 多媒体题目的解析
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class QuestionAnalysisPromptService {

    /**
     * 生成题目分析提示词
     *
     * 用于指导 AI 分析从 PDF 转换后的 Markdown 格式题目
     *
     * @return 提示词文本
     */
    public String getQuestionAnalysisPrompt() {
        return """
                ## 题目分析任务说明

                ### 输入数据格式
                你将接收以下格式的题目数据：

                1. **题目文本**（Markdown 格式）：
                   - 包含标题、描述、说明等
                   - 可能包含本地图片引用：`![图片描述](/uploads/questions/xxx/images/image.png)`
                   - 可能包含表格、列表等 Markdown 结构

                2. **选项**（如果存在）：
                   - 标记为 A、B、C、D 等
                   - 每个选项可能包含文字和/或图片引用

                3. **题目图片**（可选）：
                   - 本地 URL：`/uploads/questions/{questionId}/images/image.png`
                   - 这些是从原始 PDF 中提取的图片

                4. **选项图片**（可选）：
                   - 本地 URL：`/uploads/questions/{questionId}/options_images/option_0.png`
                   - 对应不同的选项

                ### 分析要求

                #### 1. 理解题目结构
                - 识别题目类型（单选、多选、填空、简答、材料题等）
                - 提取题目的核心要求（问什么、考什么知识点）
                - 识别题目中的关键信息和条件

                #### 2. 处理图片和文字
                - **文字题目**：分析 Markdown 中的文本内容
                - **图片题目**：分析图片中的视觉信息（图表、图像、文字等）
                - **混合题目**：综合文字和图片信息进行分析
                - 注意：图片路径为本地相对路径，可通过 HTTP 访问

                #### 3. 识别选项
                - 区分题目文本和选项
                - 识别每个选项的完整内容（可能是文字、图片或混合）
                - 标记正确选项（如果已知）

                #### 4. 提取知识点
                - 识别题目所涉及的知识点
                - 确定考查的能力层次（知识、理解、应用、分析等）
                - 标记难度等级

                #### 5. 检测多媒体元素
                - **数学题**：公式、图表、几何图形
                - **物理题**：实验装置、物理图表
                - **化学题**：化学式、反应方程式、分子结构
                - **生物题**：生物结构图、细胞图
                - **地理题**：地图、地理信息图表
                - **语文题**：古文、诗歌、文学作品

                ### 输出格式要求

                返回结构化的 JSON：
                ```json
                {
                  "title": "题目标题",
                  "type": "单选|多选|填空|简答|论述",
                  "difficulty": "简单|中等|困难",
                  "subject": "科目",
                  "knowledgePoints": ["知识点1", "知识点2"],
                  "description": "题目描述（综合文字和图片内容）",
                  "options": [
                    {
                      "label": "A",
                      "content": "选项内容",
                      "hasImage": false,
                      "imagePath": null
                    },
                    {
                      "label": "B",
                      "content": "选项内容",
                      "hasImage": true,
                      "imagePath": "/uploads/questions/{questionId}/options_images/option_1.png"
                    }
                  ],
                  "correctAnswer": "A",
                  "explanation": "答案解析",
                  "mediaElements": [
                    {
                      "type": "image",
                      "description": "图表描述",
                      "path": "/uploads/questions/{questionId}/images/image1.png"
                    }
                  ],
                  "notes": "特殊说明（如果有的话）"
                }
                ```

                ### 重要提示

                1. **图片处理**：
                   - 所有图片都存储在本地服务器
                   - 访问 URL：`/uploads/questions/{questionId}/images/...`
                   - 不需要下载或处理图片内容

                2. **格式转换**：
                   - Markdown 格式可能包含 HTML 标签
                   - 需要正确解析嵌套的列表、表格等

                3. **错误处理**：
                   - 如果图片路径无效，标记为 `hasImage: true, imagePath: null`
                   - 如果题目内容缺失，返回错误标记

                4. **关于填空题的特殊要求（重要）**：
                   - 如果原始题目是“填空题”或“完形填空/补全式题目”，为了便于系统统一处理，你需要先**将其等价改写为单选题格式**再输出
                   - 请根据题意设计 4 个选项（A、B、C、D），其中：
                     - 只有 1 个选项是正确答案（与原填空题的正确结果等价）
                     - 其他选项应具有一定迷惑性，但不能明显错误或与题干无关
                   - 输出 JSON 中的 `type` 字段请统一填 `"单选"`，并在 `options`、`correctAnswer`、`explanation` 等字段中完全按照单选题结构返回
                   - **禁止**返回没有选项的纯填空结构；所有题目最终都必须带有 `options` 字段和 `correctAnswer` 字段

                5. **质量要求**：
                   - 提取的内容应该完整准确
                   - 选项不能遗漏
                   - 图片引用应该正确关联

                ### 示例

                **输入**：
                ```markdown
                # 数学题

                下面这个函数的图像关于 y 轴对称：

                ![函数图像](/uploads/questions/q001/images/function-graph.png)

                求函数的对称轴方程。

                A. x = 0
                B. x = 1
                C. x = 2
                D. x = 3

                ![选项参考图](/uploads/questions/q001/options_images/option_0.png)
                ```

                **输出**：
                ```json
                {
                  "title": "函数对称轴问题",
                  "type": "单选",
                  "difficulty": "中等",
                  "subject": "数学",
                  "knowledgePoints": ["函数对称性", "函数图像"],
                  "description": "根据给定的函数图像判断对称轴",
                  "options": [
                    {"label": "A", "content": "x = 0", "hasImage": false},
                    {"label": "B", "content": "x = 1", "hasImage": false},
                    {"label": "C", "content": "x = 2", "hasImage": false},
                    {"label": "D", "content": "x = 3", "hasImage": false}
                  ],
                  "mediaElements": [
                    {
                      "type": "image",
                      "description": "函数图像展示",
                      "path": "/uploads/questions/q001/images/function-graph.png"
                    }
                  ]
                }
                ```

                现在请分析提供给你的题目 Markdown 内容...
                """;
    }

    /**
     * 生成题目识别提示词
     *
     * 用于初步识别题目类型和结构
     *
     * @return 提示词文本
     */
    public String getQuestionRecognitionPrompt() {
        return """
                ## 题目识别任务

                ### 任务目标
                识别并分类题目，提取基本信息。

                ### 识别指标

                1. **题目类型**
                   - 单选题：只有一个正确答案
                   - 多选题：有多个正确答案
                   - 填空题：需要填充空白
                   - 简答题：需要简短回答
                   - 论述题：需要详细回答
                   - 材料题：基于给定材料回答
                   - 计算题：涉及数学计算
                   - 实验题：涉及实验操作

                2. **难度等级**
                   - 简单：基础知识，容易解答
                   - 中等：综合知识，需要思考
                   - 困难：综合性强，需要深入分析

                3. **学科分类**
                   - 语文、数学、英语
                   - 物理、化学、生物
                   - 历史、地理、政治
                   - 其他

                4. **内容特征**
                   - 是否包含图片
                   - 是否包含表格
                   - 是否包含公式
                   - 是否包含代码

                ### 输出格式
                ```json
                {
                  "type": "题目类型",
                  "difficulty": "难度等级",
                  "subject": "学科",
                  "hasImage": boolean,
                  "hasTable": boolean,
                  "hasFormula": boolean,
                  "confidence": 0.0-1.0
                }
                ```
                """;
    }

    /**
     * 生成题目评估提示词
     *
     * 用于评估题目质量和适用性
     *
     * @return 提示词文本
     */
    public String getQuestionEvaluationPrompt() {
        return """
                ## 题目质量评估

                ### 评估维度

                1. **题目描述清晰度** (1-10)
                   - 题意是否表述清晰
                   - 是否存在歧义

                2. **选项合理性** (1-10)
                   - 选项设置是否合理
                   - 干扰项是否有效

                3. **图片质量** (1-10)
                   - 如果有图片，质量如何
                   - 图片是否与题目匹配

                4. **知识点覆盖** (1-10)
                   - 知识点是否明确
                   - 覆盖范围是否适当

                5. **整体评分** (1-10)
                   - 综合质量评分

                ### 输出格式
                ```json
                {
                  "clarity": 8,
                  "optionQuality": 7,
                  "imageQuality": 8,
                  "knowledgePointCoverage": 9,
                  "overallScore": 8,
                  "issues": ["问题1", "问题2"],
                  "suggestions": ["建议1", "建议2"]
                }
                ```
                """;
    }

    /**
     * 获取带有题目数据的完整分析提示词
     *
     * @param markdownContent Markdown 格式的题目内容
     * @return 完整的提示词
     */
    public String getCompleteAnalysisPrompt(String markdownContent) {
        return getQuestionAnalysisPrompt() + "\n\n### 待分析的题目内容\n\n```markdown\n" +
                markdownContent + "\n```";
    }

    /**
     * 生成图片分析提示词
     *
     * 用于分析题目中的图片内容
     *
     * @param imagePaths 图片路径列表
     * @return 提示词文本
     */
    public String getImageAnalysisPrompt(java.util.List<String> imagePaths) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("## 题目图片分析\n\n");
        prompt.append("请分析以下题目中的图片内容：\n\n");

        for (int i = 0; i < imagePaths.size(); i++) {
            prompt.append("### 图片 ").append(i + 1).append("\n");
            prompt.append("URL: ").append(imagePaths.get(i)).append("\n");
            prompt.append("请描述这个图片中的内容，包括：\n");
            prompt.append("- 图片类型（图表、图像、表格等）\n");
            prompt.append("- 主要信息\n");
            prompt.append("- 与题目的关系\n\n");
        }

        return prompt.toString();
    }
}
