使用中文回答
# AGENTS.md

This file provides guidance to Codex (Codex.ai/code) when working with code in this repository.

## Project Overview

This is a Business Integration System (业务集成系统) - a comprehensive educational management platform with multi-tier architecture supporting 5 different client applications. The system features AI-powered assistance, workflow capabilities, knowledge graph management, and teacher-student learning tracking.

### Architecture Components

- **Backend**: Spring Boot 3.2.0 with Java 17
- **Teacher Web**: Vue 3 monorepo (Element Plus variant - primary focus)
- **Admin Web**: Vue 3 monorepo (multiple UI framework variants)
- **Parent Mobile**: Vue 3 + Vant 4 (parent-focused mobile app)
- **Student Tablet**: Vue 3 + Vant 4 (tablet-optimized student app)
- **Databases**: PostgreSQL (primary), Neo4j (knowledge graphs), Redis (cache)

### Current Development Focus

The system is currently focusing on the **Teacher Web** application (`teacher-web/`), specifically the **Element Plus variant** (`@vben/web-ele`). This is a class and teacher management system for educational institutions.

## Common Development Commands

### Backend (Java 17 + Spring Boot)

```bash
cd backend

# Development
mvn spring-boot:run                    # Start dev server on :8080
mvn clean install                      # Build and install dependencies

# Testing
mvn test                               # Run all tests
mvn test -Dtest=ClassName              # Run specific test class

# Production
mvn package                           # Create JAR file
java -jar target/business-integration-1.0.0.jar --spring.profiles.active=prod
```

### Frontend Applications

#### Teacher Web (Primary - Monorepo)
```bash
cd teacher-web

# Development (uses pnpm workspace)
pnpm install                          # Install all dependencies
pnpm dev                              # Start Element Plus variant (:5555)
pnpm dev:ele                          # Start Element Plus variant explicitly

# Building
pnpm build                            # Build all applications
pnpm build:ele                        # Build Element Plus variant only

# Testing
pnpm test:unit                        # Run unit tests with Vitest
pnpm test:e2e                         # Run E2E tests with Playwright

# Linting and Type Checking
pnpm lint                             # ESLint check
pnpm check:type                       # TypeScript type checking
```

#### Admin Web (Monorepo)
```bash
cd admin-web

# Development (uses pnpm workspace)
pnpm install                          # Install all dependencies
pnpm dev                              # Start playground (:5555)
pnpm dev:ele                          # Start Element Plus variant
pnpm dev:antd                         # Start Ant Design variant

# Building
pnpm build                            # Build all applications
pnpm build:ele                        # Build Element Plus variant only
pnpm build:antd                       # Build Ant Design variant only

# Testing
pnpm test:unit                        # Run unit tests with Vitest
pnpm test:e2e                         # Run E2E tests with Playwright

# Linting and Type Checking
pnpm lint                             # ESLint check
pnpm check:type                       # TypeScript type checking
```

#### Parent Mobile
```bash
cd parent-mobile

# Development
pnpm install                          # Install dependencies
pnpm dev                              # Start dev server on :3001

# Building and Testing
pnpm build                            # Build for production
pnpm preview                          # Preview production build
pnpm lint                             # ESLint check
```

#### Student Tablet
```bash
cd student-tablet

# Development
pnpm install                          # Install dependencies
pnpm dev                              # Start dev server on :3003

# Building and Testing
pnpm build                            # Build for production
pnpm preview                          # Preview production build
pnpm lint                             # ESLint check
```

### Database Operations

```bash
# PostgreSQL
psql -U business_user -d business_integration -h localhost

# Redis
redis-cli

# Neo4j (for knowledge graph management)
# Access via Neo4j Browser or cypher-shell
```

## High-Level Architecture

### Multi-Application Architecture

The system supports 5 distinct client applications, each with specific optimizations:

1. **Admin Web** (`admin-web/`): PC-based administration system with monorepo architecture
2. **Parent Mobile** (`parent-mobile/`): Mobile app for parents with phone-optimized UI
3. **Student Tablet** (`student-tablet/`): Tablet-optimized app for students with advanced visualization
4. **Business Mobile** (`business-mobile/`): Mobile app for business personnel
5. **Backend Services** (`backend/`): Spring Boot API server serving all clients

### Key Architectural Patterns

#### Backend Architecture
- **Service Layer**: Direct service classes (no interfaces) following the Cursor rules
- **Data Access**: MyBatis-Plus for PostgreSQL, custom repositories for Neo4j
- **Authentication**: JWT-based with role-based access control (RBAC)
- **File Handling**: MinIO for object storage with comprehensive image processing
- **AI Integration**: OpenAI API integration for content processing and question generation

#### Frontend Architecture Patterns
- **Vue 3 Composition API**: All applications use `<script setup>` syntax
- **State Management**: Pinia for reactive state management
- **Routing**: Vue Router 4 with route guards for authentication
- **HTTP Client**: Axios with request/response interceptors
- **Mobile Optimization**: Vant 4 components with px-to-viewport conversion

### Database Architecture

#### Multi-Database Strategy
- **PostgreSQL**: Primary transactional database (user data, business records)
- **Neo4j**: Knowledge graph storage for learning content and dependencies
- **Redis**: Caching and session management

#### Important Database Design Decisions

**UUID vs VARCHAR(50) for IDs**:
- All ID columns use **VARCHAR(50)** instead of native UUID type
- Reason: Avoid PostgreSQL type casting issues (`uuid = character varying` operator errors)
- Database generates UUIDs automatically via `gen_random_uuid()`
- Java code works with String IDs directly - no UUID type conversions needed
- Pattern: Use `selectById(String id)` directly without casting

**Key Tables**:
- `classes` - Class information (id, name, grade, academic_year, status, remark)
- `teachers` - Teacher information with user_id linkage
- `teacher_subjects` - Teacher-subject relationships
- `teacher_class_relations` - Teacher-class-subject relationships
- `subjects` - Subject/course information
- `sys_user` - Unified user authentication table (all user types)

**Status Enumerations**:
- `ClassStatus`: ACTIVE (正常), ARCHIVED (已归档), INACTIVE (已停用)
- Always provide status description in VO objects for frontend display

#### Key Database Concepts
- **Knowledge Points**: Hierarchical learning content with prerequisite relationships
- **User Progress**: Tracking student learning paths and mastery levels
- **Adaptive Learning**: AI-driven personalized content recommendations
- **Unified User System**: All users (teachers, admins, students) in `sys_user` table with role differentiation

### Important Development Patterns

#### Backend Development

**Service Layer Pattern** (no interfaces - following project conventions):
```java
@Service
@Slf4j
public class ClassService {

    @Autowired
    private ClassMapper classMapper;

    @Autowired
    private TeacherMapper teacherMapper;

    public ClassVO getClassById(String id) {
        Class clazz = classMapper.selectById(id);
        if (clazz == null) {
            throw new RuntimeException("班级不存在");
        }
        return convertToVO(clazz);
    }

    private ClassVO convertToVO(Class clazz) {
        ClassVO vo = new ClassVO();
        BeanUtils.copyProperties(clazz, vo);

        // Add computed fields
        vo.setClassName(clazz.getName());
        vo.setStatusDesc(ClassStatus.fromCode(clazz.getStatus()).getDescription());

        return vo;
    }
}
```

**Key Backend Patterns**:
- Use MyBatis-Plus `LambdaQueryWrapper` for type-safe queries
- Use `selectById(String id)` directly - IDs are VARCHAR(50)
- Always convert Entity to VO before returning to controller
- Add computed fields (like statusDesc, teacherCount) in VO conversion
- Use `SecurityUtils.getCurrentUserId()` to get authenticated user
- Use `@Transactional` for operations that modify multiple tables

**VO Pattern**:
- Create separate VO classes for API responses
- Include both database fields and computed fields
- Map field names for frontend compatibility (e.g., `className`, `schoolYear`)
- Add status descriptions in Chinese for frontend display

#### Frontend Component Pattern
```vue
<template>
  <div class="my-classes-container">
    <el-table :data="classList" border stripe>
      <el-table-column prop="name" label="班级名称" />
      <el-table-column prop="statusDesc" label="状态" />
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleEdit(row)">
            编辑
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getMyClassListApi, type ClassVO } from '#/api/core/class'

const classList = ref<ClassVO[]>([])

const loadClassList = async () => {
  const res = await getMyClassListApi({ current: 1, size: 10 })
  classList.value = res.records
}

const handleEdit = (row: ClassVO) => {
  // Handle edit logic
}

onMounted(() => {
  loadClassList()
})
</script>
```

**Key Frontend Patterns**:
- Use Element Plus components (`el-table`, `el-dialog`, `el-form`)
- TypeScript with `<script setup lang="ts">`
- API calls defined in separate `/api` modules
- Use `ref` and `reactive` for component state
- Computed properties for derived data (e.g., auto-generated class names)
- Watchers for reactive updates
- ElMessage for user notifications

### Port Configuration

- **Backend API**: 8080
- **Admin Web**: 5555
- **Parent Mobile**: 3001
- **Student Tablet**: 3003
- **Business Mobile**: 3002
- **PostgreSQL**: 5432
- **Redis**: 6379
- **Neo4j**: 7474 (HTTP), 7687 (Bolt)

### File Upload and Processing

The system handles comprehensive file operations:
- **Images**: Automatic thumbnail generation, format conversion, web optimization
- **Documents**: PDF processing with OCR capabilities
- **Knowledge Content**: AI-powered extraction and structuring

### AI and Knowledge Management

- **Knowledge Graph**: Neo4j-based storage of learning content relationships
- **Adaptive Learning**: AI algorithms for personalized content delivery
- **Question Generation**: Automated question creation from learning materials
- **Progress Tracking**: Real-time monitoring of student learning paths

### Environment Configuration

- **Development**: `application-dev.yml` with local database connections
- **Production**: `application-prod.yml` with optimized settings
- **Frontend**: Environment-specific configuration via Vite env files

## Testing Strategy

### Backend Testing
- **Unit Tests**: JUnit 5 for service layer testing
- **Integration Tests**: Spring Boot Test with @SpringBootTest
- **Database Tests**: @DataJpaTest with H2 in-memory database

### Frontend Testing
- **Unit Tests**: Vitest with happy-dom for component testing
- **E2E Tests**: Playwright for full application testing
- **Component Testing**: Vue Test Utils for component isolation

## Development Workflow

1. **Backend First**: API endpoints and business logic implementation
2. **Frontend Integration**: Consume APIs and implement UI components
3. **Testing**: Unit and integration testing at each layer
4. **Cross-Platform**: Ensure compatibility across all client applications

## Common Patterns and Utilities

### Request Enhancement
All frontend applications include automatic request enhancement:
- Request ID generation and tracking
- Token management and refresh
- Client type identification
- Comprehensive error handling

### Logging Strategy
- **Backend**: Structured logging with Logback, request tracing via MDC
- **Frontend**: Development console logging, production error reporting

### State Management Patterns
- **Global State**: Pinia stores for user session, application settings
- **Local State**: Vue 3 ref/reactive for component-level state
- **Persistent State**: localStorage for user preferences

## Common Issues and Solutions

### Database-Related Issues

**UUID Type Casting Errors**:
- **Symptom**: `ERROR: operator does not exist: uuid = character varying`
- **Cause**: Mixing UUID database columns with VARCHAR strings in queries
- **Solution**: All ID columns have been migrated to VARCHAR(50). Use `selectById(String id)` directly without type casting
- **Never use**: `CAST(id AS TEXT)` or `id::uuid` in queries

**Foreign Key Constraints During Migration**:
- Always drop foreign key constraints before altering column types
- Recreate constraints after all related columns are updated
- Use transaction blocks to ensure atomicity

### Backend Development Issues

**Missing Mapper Injection**:
- **Symptom**: `Cannot find symbol - variable xxxMapper`
- **Solution**: Add `@Autowired private XxxMapper xxxMapper;` field declaration
- Check imports: `import com.business.integration.mapper.XxxMapper;`

**Entity vs VO Confusion**:
- **Rule**: Never return Entity objects directly from Service/Controller
- Always create VO classes for API responses
- VOs should include computed fields that frontend needs

### Frontend Development Issues

**Field Name Mismatch**:
- **Symptom**: Frontend displays undefined or empty values
- **Cause**: Backend sends `academicYear` but frontend expects `schoolYear`
- **Solution**: Map field names in VO `convertToVO()` method
- Example: `vo.setSchoolYear(entity.getAcademicYear())`

**Status Display**:
- Don't display raw status codes (ACTIVE) to users
- Always provide `statusDesc` field with Chinese description
- Use enum classes to map codes to descriptions

This architecture enables rapid development across multiple platforms while maintaining consistency and leveraging modern web technologies.