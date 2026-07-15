# Recommender Model: TBD

## 定位

用于学生练习题目的低延迟排序。

## 基座模型

推荐第一阶段使用传统机器学习模型，而不是 LLM：

- LightGBM
- XGBoost
- Logistic Regression baseline

后续可演进：

- Learning to Rank
- Contextual Bandit
- BKT / DKT 知识追踪

## 输入特征

- 学生能力值
- 知识点掌握度
- 题目难度
- 题目历史正确率
- 平均答题时长
- 是否近期做过
- 是否薄弱知识点
- Neo4j 图谱距离
- Milvus 相似度

## 输出

- 候选题排序分
- 推荐理由标签
- 是否需要 Java 规则兜底

## 部署约定

当前目录只保留模型规划，不提交训练产物。

学生在线推荐必须低延迟，LLM 不进入每题阻塞链路。

## 状态

待推荐日志和答题反馈数据沉淀。
