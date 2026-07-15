// ========================================
// Neo4j 知识点测试数据
// 用途：测试学生统计功能
// 学科：数学
// 年级：一年级、二年级（小学）
// ========================================

// 清空现有数据（可选，谨慎使用）
// MATCH (n:KnowledgePoint) DETACH DELETE n;

// ========================================
// 一年级数学知识点
// ========================================

// 1. 数的认识
CREATE (kp1:KnowledgePoint {
  id: 'kp-math-1-001',
  name: '10以内数的认识',
  description: '学习1-10的数字认识、大小比较和顺序',
  keywords: '数字,认识,比较',
  subject: '数学',
  grade: '一年级',
  semester: '上册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 1
});

CREATE (kp2:KnowledgePoint {
  id: 'kp-math-1-002',
  name: '10以内加法',
  description: '学习10以内的加法运算',
  keywords: '加法,运算',
  subject: '数学',
  grade: '一年级',
  semester: '上册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 2
});

CREATE (kp3:KnowledgePoint {
  id: 'kp-math-1-003',
  name: '10以内减法',
  description: '学习10以内的减法运算',
  keywords: '减法,运算',
  subject: '数学',
  grade: '一年级',
  semester: '上册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 2
});

CREATE (kp4:KnowledgePoint {
  id: 'kp-math-1-004',
  name: '20以内数的认识',
  description: '学习11-20的数字认识',
  keywords: '数字,认识',
  subject: '数学',
  grade: '一年级',
  semester: '下册',
  editionId: '人教版',
  importance: 4,
  inherentDifficulty: 2
});

CREATE (kp5:KnowledgePoint {
  id: 'kp-math-1-005',
  name: '20以内进位加法',
  description: '学习20以内的进位加法',
  keywords: '加法,进位',
  subject: '数学',
  grade: '一年级',
  semester: '下册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 3
});

CREATE (kp6:KnowledgePoint {
  id: 'kp-math-1-006',
  name: '20以内退位减法',
  description: '学习20以内的退位减法',
  keywords: '减法,退位',
  subject: '数学',
  grade: '一年级',
  semester: '下册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 3
});

// ========================================
// 二年级数学知识点
// ========================================

CREATE (kp7:KnowledgePoint {
  id: 'kp-math-2-001',
  name: '100以内数的认识',
  description: '学习100以内的数字',
  keywords: '数字,认识',
  subject: '数学',
  grade: '二年级',
  semester: '上册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 2
});

CREATE (kp8:KnowledgePoint {
  id: 'kp-math-2-002',
  name: '100以内加减法',
  description: '学习100以内的加减法运算',
  keywords: '加法,减法',
  subject: '数学',
  grade: '二年级',
  semester: '上册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 3
});

CREATE (kp9:KnowledgePoint {
  id: 'kp-math-2-003',
  name: '乘法口诀',
  description: '学习乘法口诀表',
  keywords: '乘法,口诀',
  subject: '数学',
  grade: '二年级',
  semester: '上册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 3
});

CREATE (kp10:KnowledgePoint {
  id: 'kp-math-2-004',
  name: '表内除法',
  description: '学习表内除法',
  keywords: '除法',
  subject: '数学',
  grade: '二年级',
  semester: '下册',
  editionId: '人教版',
  importance: 5,
  inherentDifficulty: 4
});

// ========================================
// 建立依赖关系
// ========================================

// 一年级知识点依赖
MATCH (kp2:KnowledgePoint {id: 'kp-math-1-002'})
MATCH (kp1:KnowledgePoint {id: 'kp-math-1-001'})
CREATE (kp2)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '加法运算需要先认识数字',
  suggestedMastery: 80
}]->(kp1);

MATCH (kp3:KnowledgePoint {id: 'kp-math-1-003'})
MATCH (kp1:KnowledgePoint {id: 'kp-math-1-001'})
CREATE (kp3)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '减法运算需要先认识数字',
  suggestedMastery: 80
}]->(kp1);

MATCH (kp4:KnowledgePoint {id: 'kp-math-1-004'})
MATCH (kp1:KnowledgePoint {id: 'kp-math-1-001'})
CREATE (kp4)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '20以内数的认识基于10以内',
  suggestedMastery: 90
}]->(kp1);

MATCH (kp5:KnowledgePoint {id: 'kp-math-1-005'})
MATCH (kp2:KnowledgePoint {id: 'kp-math-1-002'})
CREATE (kp5)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '进位加法基于普通加法',
  suggestedMastery: 85
}]->(kp2);

MATCH (kp5:KnowledgePoint {id: 'kp-math-1-005'})
MATCH (kp4:KnowledgePoint {id: 'kp-math-1-004'})
CREATE (kp5)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '进位加法需要认识20以内的数',
  suggestedMastery: 80
}]->(kp4);

MATCH (kp6:KnowledgePoint {id: 'kp-math-1-006'})
MATCH (kp3:KnowledgePoint {id: 'kp-math-1-003'})
CREATE (kp6)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '退位减法基于普通减法',
  suggestedMastery: 85
}]->(kp3);

// 二年级知识点依赖
MATCH (kp7:KnowledgePoint {id: 'kp-math-2-001'})
MATCH (kp4:KnowledgePoint {id: 'kp-math-1-004'})
CREATE (kp7)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '100以内数的认识基于20以内',
  suggestedMastery: 90
}]->(kp4);

MATCH (kp8:KnowledgePoint {id: 'kp-math-2-002'})
MATCH (kp5:KnowledgePoint {id: 'kp-math-1-005'})
CREATE (kp8)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '100以内加减法基于20以内进位加法',
  suggestedMastery: 85
}]->(kp5);

MATCH (kp9:KnowledgePoint {id: 'kp-math-2-003'})
MATCH (kp8:KnowledgePoint {id: 'kp-math-2-002'})
CREATE (kp9)-[:PREREQUISITE {
  strength: 'SHOULD',
  reason: '乘法口诀需要一定的加减法基础',
  suggestedMastery: 70
}]->(kp8);

MATCH (kp10:KnowledgePoint {id: 'kp-math-2-004'})
MATCH (kp9:KnowledgePoint {id: 'kp-math-2-003'})
CREATE (kp10)-[:PREREQUISITE {
  strength: 'MUST',
  reason: '除法是乘法的逆运算',
  suggestedMastery: 90
}]->(kp9);

// ========================================
// 查询验证
// ========================================

// 查询所有知识点
MATCH (kp:KnowledgePoint)
RETURN kp.grade AS 年级, kp.name AS 知识点名称, kp.importance AS 重要性
ORDER BY kp.grade, kp.semester, kp.id;

// 查询所有依赖关系
MATCH (source:KnowledgePoint)-[r:PREREQUISITE]->(target:KnowledgePoint)
RETURN source.name AS 知识点, target.name AS 前置知识点, r.strength AS 强度
ORDER BY source.grade, source.name;

