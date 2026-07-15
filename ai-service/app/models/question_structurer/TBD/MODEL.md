# Question Structurer Model: TBD

## 定位

用于将 MinerU 输出的 Markdown / JSON / 图片信息转换为业务题库标准结构。

## 基座模型

暂不固定。

可选方向：

- 通用 LLM + JSON Schema 约束
- 教师确认数据积累后做 SFT 微调
- 私有化场景使用客户指定基座模型微调

## 输入

- 年级、学科、考试类型、教材版本
- MinerU Markdown
- MinerU 原始 JSON
- 图片 URL
- 候选知识点/题型

## 输出

- 题干
- 题型
- 选项
- 正确答案
- 答案解析
- 知识点
- 难度
- 预计用时

## 部署约定

当前目录只保留模型规划，不提交权重文件。

## 状态

待选型，后续基于老师确认数据训练。
