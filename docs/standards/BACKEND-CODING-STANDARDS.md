# 后端编码规范

## 📋 目录

- [1. 命名规范](#1-命名规范)
- [2. 代码结构规范](#2-代码结构规范)
- [3. Controller 层规范](#3-controller-层规范)
- [4. Service 层规范](#4-service-层规范)
- [5. Mapper 层规范](#5-mapper-层规范)
- [6. 实体类规范](#6-实体类规范)
- [7. 异常处理规范](#7-异常处理规范)
- [8. 日志规范](#8-日志规范)
- [9. 注释规范](#9-注释规范)
- [10. 最佳实践](#10-最佳实践)
- [11. 代码审查清单](#11-代码审查清单)

---

## 1. 命名规范

### 1.1 包命名

- **规则**: 全小写，使用点分隔
- **示例**:
  ```
  com.business.integration.controller
  com.business.integration.service
  com.business.integration.mapper
  com.business.integration.entity
  com.business.integration.dto
  com.business.integration.vo
  com.business.integration.common.utils
  ```

### 1.2 类命名

#### Controller 类
```java
// ✅ 使用名词 + Controller 后缀
@RestController
@RequestMapping("/api/user")
public class UserController {}

@RestController
@RequestMapping("/api/business")
public class BusinessController {}

// ❌ 避免
public class User {}           // 缺少后缀
public class UserCtrl {}       // 缩写不清晰
```

#### Service 类
```java
// ✅ 使用名词 + Service 后缀（不使用接口）
@Service
public class UserService {}

@Service
public class BusinessService {}

// ❌ 避免使用接口（项目规范）
public interface UserService {}      // ❌
public class UserServiceImpl {}      // ❌
```

#### Mapper 类
```java
// ✅ 使用名词 + Mapper 后缀
@Mapper
public interface UserMapper extends BaseMapper<User> {}

@Mapper
public interface BusinessMapper extends BaseMapper<Business> {}
```

#### Entity 类
```java
// ✅ 使用名词，代表数据库表
@TableName("sys_user")
public class User {}

@TableName("business_order")
public class BusinessOrder {}
```

#### DTO/VO 类
```java
// ✅ DTO: 数据传输对象（请求参数）
public class UserDTO {}
public class LoginDTO {}
public class CreateBusinessDTO {}

// ✅ VO: 视图对象（响应数据）
public class UserVO {}
public class BusinessVO {}
public class StatisticsVO {}
```

### 1.3 方法命名

```java
// ✅ 使用动词开头，camelCase
public User getUserById(Long id) {}
public List<User> listUsers() {}
public void updateUser(User user) {}
public void deleteUser(Long id) {}
public boolean checkPermission() {}
public boolean isAdmin() {}
public boolean hasPermission() {}

// ❌ 避免
public User user(Long id) {}           // 缺少动词
public User get_user_by_id(Long id) {} // 使用下划线
public User GETUSER(Long id) {}        // 全大写
```

### 1.4 变量命名

```java
// ✅ camelCase，有意义的名称
private Long userId;
private String userName;
private List<User> userList;
private boolean isActive;
private boolean hasPermission;

// ❌ 避免
private Long id;           // 太通用
private String name;       // 太通用
private List<User> list;   // 不明确
private boolean flag;      // 不明确
private String a, b, c;    // 无意义
```

### 1.5 常量命名

```java
// ✅ UPPER_SNAKE_CASE
public static final String API_BASE_URL = "http://api.example.com";
public static final int MAX_RETRY_COUNT = 3;
public static final long DEFAULT_TIMEOUT = 30000L;

// 常量类
public class Constants {
    public static final String SUCCESS_CODE = "0";
    public static final String ERROR_CODE = "1";
    
    // 私有构造函数防止实例化
    private Constants() {
        throw new AssertionError("Cannot instantiate constants class");
    }
}
```

---

## 2. 代码结构规范

### 2.1 项目分层

```
backend/
└── src/main/java/com/business/integration/
    ├── common/              # 公共模块
    │   ├── annotation/      # 自定义注解
    │   ├── aspect/          # 切面
    │   ├── constant/        # 常量
    │   ├── exception/       # 异常类
    │   ├── result/          # 统一返回结果
    │   └── utils/           # 工具类
    ├── config/              # 配置类
    ├── controller/          # 控制器
    │   ├── system/          # 系统管理
    │   ├── workflow/        # 工作流
    │   └── business/        # 业务管理
    ├── service/             # 服务层
    ├── mapper/              # 数据访问层
    ├── entity/              # 实体类
    ├── dto/                 # 数据传输对象
    ├── vo/                  # 视图对象
    ├── filter/              # 过滤器
    ├── interceptor/         # 拦截器
    └── handler/             # 处理器
```

### 2.2 类内部结构顺序

```java
@Service
@Slf4j
public class UserService {
    
    // 1. 常量
    private static final int MAX_PAGE_SIZE = 100;
    
    // 2. 静态变量
    private static final Map<String, String> CACHE = new HashMap<>();
    
    // 3. 成员变量（依赖注入）
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    // 4. 构造函数（可选）
    
    // 5. 公共方法
    public UserVO getUserById(Long id) {
        // 实现
    }
    
    public List<UserVO> listUsers(UserDTO dto) {
        // 实现
    }
    
    // 6. 私有方法
    private void validateUser(UserDTO dto) {
        // 实现
    }
    
    private UserVO convertToVO(User user) {
        // 实现
    }
}
```

---

## 3. Controller 层规范

### 3.1 基本结构

```java
@RestController
@RequestMapping("/api/user")
@Api(tags = "用户管理")
@Slf4j
public class UserController {
    
    @Autowired
    private UserService userService;
    
    /**
     * 获取用户信息
     *
     * @param id 用户ID
     * @return 用户信息
     */
    @GetMapping("/{id}")
    @ApiOperation("获取用户信息")
    public Result<UserVO> getUserById(@PathVariable Long id) {
        log.info("获取用户信息, id: {}", id);
        UserVO user = userService.getUserById(id);
        return Result.success(user);
    }
    
    /**
     * 分页查询用户列表
     *
     * @param dto 查询参数
     * @return 用户列表
     */
    @PostMapping("/list")
    @ApiOperation("分页查询用户列表")
    public Result<PageResult<UserVO>> listUsers(@RequestBody @Valid UserQueryDTO dto) {
        log.info("分页查询用户列表, dto: {}", dto);
        PageResult<UserVO> result = userService.listUsers(dto);
        return Result.success(result);
    }
    
    /**
     * 创建用户
     *
     * @param dto 用户信息
     * @return 创建结果
     */
    @PostMapping
    @ApiOperation("创建用户")
    public Result<Void> createUser(@RequestBody @Valid CreateUserDTO dto) {
        log.info("创建用户, dto: {}", dto);
        userService.createUser(dto);
        return Result.success();
    }
    
    /**
     * 更新用户
     *
     * @param id  用户ID
     * @param dto 用户信息
     * @return 更新结果
     */
    @PutMapping("/{id}")
    @ApiOperation("更新用户")
    public Result<Void> updateUser(
        @PathVariable Long id,
        @RequestBody @Valid UpdateUserDTO dto
    ) {
        log.info("更新用户, id: {}, dto: {}", id, dto);
        userService.updateUser(id, dto);
        return Result.success();
    }
    
    /**
     * 删除用户
     *
     * @param id 用户ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    @ApiOperation("删除用户")
    public Result<Void> deleteUser(@PathVariable Long id) {
        log.info("删除用户, id: {}", id);
        userService.deleteUser(id);
        return Result.success();
    }
}
```

### 3.2 RESTful API 规范

```java
// ✅ 使用标准 HTTP 方法
@GetMapping          // 查询
@PostMapping         // 创建
@PutMapping          // 更新（全量）
@PatchMapping        // 更新（部分）
@DeleteMapping       // 删除

// ✅ URL 命名
/api/user            // 资源名称用单数
/api/user/{id}       // 获取单个资源
/api/user/list       // 获取列表
/api/user/{id}/orders // 获取用户的订单

// ❌ 避免
/api/getUser         // 不要在 URL 中使用动词
/api/user_list       // 不要使用下划线
/api/users/{id}      // 保持资源名称一致
```

### 3.3 参数验证

```java
public class CreateUserDTO {
    
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20之间")
    private String username;
    
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20之间")
    private String password;
    
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
    
    @NotNull(message = "年龄不能为空")
    @Min(value = 18, message = "年龄必须大于18岁")
    @Max(value = 100, message = "年龄必须小于100岁")
    private Integer age;
    
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
```

---

## 4. Service 层规范

### 4.1 基本结构（不使用接口）

```java
@Service
@Slf4j
public class UserService {
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    /**
     * 根据ID获取用户信息
     *
     * @param id 用户ID
     * @return 用户信息
     * @throws BusinessException 用户不存在时抛出
     */
    public UserVO getUserById(Long id) {
        // 1. 参数验证
        if (id == null || id <= 0) {
            throw new BusinessException("用户ID不能为空");
        }
        
        // 2. 查询数据
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 3. 转换为 VO
        return convertToVO(user);
    }
    
    /**
     * 分页查询用户列表
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    public PageResult<UserVO> listUsers(UserQueryDTO dto) {
        // 1. 构建查询条件
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(dto.getUsername()), 
                     User::getUsername, dto.getUsername())
               .eq(dto.getStatus() != null, 
                   User::getStatus, dto.getStatus())
               .orderByDesc(User::getCreateTime);
        
        // 2. 分页查询
        Page<User> page = new Page<>(dto.getPageNo(), dto.getPageSize());
        Page<User> result = userMapper.selectPage(page, wrapper);
        
        // 3. 转换为 VO
        List<UserVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        
        // 4. 返回结果
        return PageResult.of(result.getTotal(), voList);
    }
    
    /**
     * 创建用户
     *
     * @param dto 用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createUser(CreateUserDTO dto) {
        // 1. 验证用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, dto.getUsername());
        Long count = userMapper.selectCount(wrapper);
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }
        
        // 2. 构建实体
        User user = new User();
        BeanUtil.copyProperties(dto, user);
        user.setPassword(encryptPassword(dto.getPassword()));
        user.setCreateTime(LocalDateTime.now());
        
        // 3. 保存
        userMapper.insert(user);
        
        // 4. 清除缓存
        clearUserCache(user.getId());
    }
    
    /**
     * 更新用户
     *
     * @param id  用户ID
     * @param dto 用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long id, UpdateUserDTO dto) {
        // 1. 验证用户是否存在
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 2. 更新字段
        BeanUtil.copyProperties(dto, user, "id", "createTime");
        user.setUpdateTime(LocalDateTime.now());
        
        // 3. 保存
        userMapper.updateById(user);
        
        // 4. 清除缓存
        clearUserCache(id);
    }
    
    /**
     * 删除用户
     *
     * @param id 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        // 1. 验证用户是否存在
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        
        // 2. 逻辑删除
        userMapper.deleteById(id);
        
        // 3. 清除缓存
        clearUserCache(id);
    }
    
    // ==================== 私有方法 ====================
    
    /**
     * 转换为 VO
     */
    private UserVO convertToVO(User user) {
        UserVO vo = new UserVO();
        BeanUtil.copyProperties(user, vo);
        return vo;
    }
    
    /**
     * 加密密码
     */
    private String encryptPassword(String password) {
        // 使用 BCrypt 或其他加密算法
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }
    
    /**
     * 清除用户缓存
     */
    private void clearUserCache(Long userId) {
        String cacheKey = "user:" + userId;
        redisTemplate.delete(cacheKey);
    }
}
```

### 4.2 事务管理

```java
// ✅ 使用 @Transactional 注解
@Transactional(rollbackFor = Exception.class)
public void createUser(CreateUserDTO dto) {
    // 数据库操作
}

// ✅ 只在必要时使用事务（涉及多个写操作）
@Transactional(rollbackFor = Exception.class)
public void transferMoney(Long fromId, Long toId, BigDecimal amount) {
    // 扣款
    accountMapper.deduct(fromId, amount);
    // 入款
    accountMapper.credit(toId, amount);
    // 记录流水
    transactionMapper.insert(record);
}

// ❌ 避免在只读操作上使用事务
public UserVO getUserById(Long id) {
    // 只读操作，不需要事务
}
```

---

## 5. Mapper 层规范

### 5.1 基本定义

```java
@Mapper
public interface UserMapper extends BaseMapper<User> {
    
    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    User selectByUsername(@Param("username") String username);
    
    /**
     * 查询活跃用户列表
     *
     * @return 用户列表
     */
    List<User> selectActiveUsers();
    
    /**
     * 统计用户数量
     *
     * @param status 状态
     * @return 数量
     */
    Long countByStatus(@Param("status") Integer status);
}
```

### 5.2 XML 配置

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.business.integration.mapper.UserMapper">
    
    <!-- 基础字段 -->
    <sql id="baseColumns">
        id, username, email, phone, status, create_time, update_time
    </sql>
    
    <!-- 根据用户名查询用户 -->
    <select id="selectByUsername" resultType="com.business.integration.entity.User">
        SELECT <include refid="baseColumns"/>
        FROM sys_user
        WHERE username = #{username}
        AND deleted = 0
    </select>
    
    <!-- 查询活跃用户列表 -->
    <select id="selectActiveUsers" resultType="com.business.integration.entity.User">
        SELECT <include refid="baseColumns"/>
        FROM sys_user
        WHERE status = 1
        AND deleted = 0
        ORDER BY create_time DESC
    </select>
    
    <!-- 统计用户数量 -->
    <select id="countByStatus" resultType="java.lang.Long">
        SELECT COUNT(*)
        FROM sys_user
        WHERE status = #{status}
        AND deleted = 0
    </select>
</mapper>
```

---

## 6. 实体类规范

### 6.1 Entity 类

```java
@Data
@TableName("sys_user")
@ApiModel("用户实体")
public class User implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 用户ID
     */
    @TableId(type = IdType.AUTO)
    @ApiModelProperty("用户ID")
    private Long id;
    
    /**
     * 用户名
     */
    @ApiModelProperty("用户名")
    private String username;
    
    /**
     * 密码
     */
    @ApiModelProperty("密码")
    private String password;
    
    /**
     * 邮箱
     */
    @ApiModelProperty("邮箱")
    private String email;
    
    /**
     * 手机号
     */
    @ApiModelProperty("手机号")
    private String phone;
    
    /**
     * 状态：0-禁用，1-启用
     */
    @ApiModelProperty("状态：0-禁用，1-启用")
    private Integer status;
    
    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;
    
    /**
     * 逻辑删除：0-未删除，1-已删除
     */
    @TableLogic
    @ApiModelProperty("逻辑删除")
    private Integer deleted;
}
```

### 6.2 DTO 类

```java
@Data
@ApiModel("创建用户 DTO")
public class CreateUserDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20之间")
    @ApiModelProperty(value = "用户名", required = true)
    private String username;
    
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20之间")
    @ApiModelProperty(value = "密码", required = true)
    private String password;
    
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @ApiModelProperty(value = "邮箱", required = true)
    private String email;
    
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    @ApiModelProperty("手机号")
    private String phone;
}
```

### 6.3 VO 类

```java
@Data
@ApiModel("用户 VO")
public class UserVO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    @ApiModelProperty("用户ID")
    private Long id;
    
    @ApiModelProperty("用户名")
    private String username;
    
    @ApiModelProperty("邮箱")
    private String email;
    
    @ApiModelProperty("手机号")
    private String phone;
    
    @ApiModelProperty("状态")
    private Integer status;
    
    @ApiModelProperty("状态文本")
    private String statusText;
    
    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;
    
    // 注意：VO 不包含密码等敏感信息
}
```

---

## 7. 异常处理规范

### 7.1 自定义异常

```java
/**
 * 业务异常
 */
public class BusinessException extends RuntimeException {
    
    private String code;
    private String message;
    
    public BusinessException(String message) {
        super(message);
        this.message = message;
        this.code = "BUSINESS_ERROR";
    }
    
    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }
    
    // Getters
}
```

### 7.2 全局异常处理

```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    /**
     * 业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.error("业务异常: {}", e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }
    
    /**
     * 参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<?> handleValidationException(MethodArgumentNotValidException e) {
        BindingResult bindingResult = e.getBindingResult();
        String message = bindingResult.getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.error("参数校验失败: {}", message);
        return Result.fail("VALIDATION_ERROR", message);
    }
    
    /**
     * 系统异常
     */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.fail("SYSTEM_ERROR", "系统错误，请稍后重试");
    }
}
```

### 7.3 异常使用规范

```java
// ✅ 抛出业务异常
if (user == null) {
    throw new BusinessException("用户不存在");
}

// ✅ 抛出带错误码的异常
if (balance < amount) {
    throw new BusinessException("INSUFFICIENT_BALANCE", "余额不足");
}

// ❌ 避免吞掉异常
try {
    // ...
} catch (Exception e) {
    // 什么都不做 - 错误！
}

// ✅ 记录异常日志
try {
    // ...
} catch (Exception e) {
    log.error("处理失败", e);
    throw new BusinessException("处理失败: " + e.getMessage());
}
```

---

## 8. 日志规范

### 8.1 日志级别

```java
@Slf4j
public class UserService {
    
    public void processUser(Long userId) {
        // DEBUG: 详细的调试信息
        log.debug("开始处理用户, userId: {}", userId);
        
        // INFO: 重要的业务流程信息
        log.info("用户登录成功, userId: {}", userId);
        
        // WARN: 警告信息，系统可以继续运行
        log.warn("用户尝试访问无权限资源, userId: {}, resource: {}", 
                 userId, resource);
        
        // ERROR: 错误信息，需要关注
        try {
            // ...
        } catch (Exception e) {
            log.error("处理用户失败, userId: {}", userId, e);
        }
    }
}
```

### 8.2 日志内容规范

```java
// ✅ 使用占位符，提供关键信息
log.info("用户登录, username: {}, ip: {}", username, ip);
log.error("保存用户失败, userId: {}, error: {}", userId, e.getMessage(), e);

// ✅ 记录方法入口和出口
public UserVO getUserById(Long id) {
    log.info("获取用户信息, id: {}", id);
    // ...
    log.info("获取用户信息成功, id: {}, username: {}", id, user.getUsername());
    return vo;
}

// ❌ 避免拼接字符串
log.info("用户登录: " + username);  // 性能差

// ❌ 避免记录敏感信息
log.info("用户密码: {}", password);  // 不安全
log.info("用户身份证: {}", idCard);  // 不安全

// ✅ 敏感信息脱敏
log.info("用户手机号: {}", maskPhone(phone));  // 138****5678
```

### 8.3 Logback 配置

参考 `backend/LOG-CONFIGURATION.md` 和 `backend/logback-spring.xml`

---

## 9. 注释规范

### 9.1 类注释

```java
/**
 * 用户服务
 * 
 * <p>提供用户管理相关功能，包括：</p>
 * <ul>
 *   <li>用户信息的增删改查</li>
 *   <li>用户权限验证</li>
 *   <li>用户状态管理</li>
 * </ul>
 *
 * @author 张三
 * @since 2025-10-15
 */
@Service
@Slf4j
public class UserService {
    // ...
}
```

### 9.2 方法注释

```java
/**
 * 根据用户ID获取用户信息
 *
 * <p>如果用户不存在，将抛出 BusinessException</p>
 *
 * @param id 用户ID，不能为空
 * @return 用户信息
 * @throws BusinessException 用户不存在时抛出
 */
public UserVO getUserById(Long id) {
    // ...
}
```

### 9.3 复杂逻辑注释

```java
public void calculateBonus(User user) {
    // 根据业务规则计算奖金：
    // 1. 基础奖金 = 工资 * 0.1
    // 2. 如果是管理员，额外增加 20%
    // 3. 如果工作年限超过 5 年，额外增加 10%
    BigDecimal bonus = salary.multiply(BigDecimal.valueOf(0.1));
    
    if (user.isAdmin()) {
        bonus = bonus.multiply(BigDecimal.valueOf(1.2));
    }
    
    if (user.getWorkYears() > 5) {
        bonus = bonus.multiply(BigDecimal.valueOf(1.1));
    }
}
```

---

## 10. 最佳实践

### 10.1 使用 Lombok

```java
// ✅ 使用 @Data 简化 getter/setter
@Data
public class User {
    private Long id;
    private String name;
}

// ✅ 使用 @Slf4j 简化日志
@Slf4j
public class UserService {
    public void process() {
        log.info("Processing...");
    }
}

// ✅ 使用 @Builder 构建对象
@Data
@Builder
public class User {
    private Long id;
    private String name;
}

User user = User.builder()
        .id(1L)
        .name("John")
        .build();
```

### 10.2 使用工具类

```java
// ✅ 使用 Hutool 工具类
// 字符串工具
if (StrUtil.isNotBlank(username)) {}

// 集合工具
List<String> list = CollUtil.newArrayList("a", "b", "c");

// Bean 拷贝
BeanUtil.copyProperties(source, target);

// 日期工具
String dateStr = DateUtil.format(new Date(), "yyyy-MM-dd");
```

### 10.3 参数验证

```java
// ✅ Controller 层使用 @Valid
@PostMapping
public Result<Void> createUser(@RequestBody @Valid CreateUserDTO dto) {
    // ...
}

// ✅ Service 层使用断言
public void updateUser(Long id, UpdateUserDTO dto) {
    Assert.notNull(id, "用户ID不能为空");
    Assert.notNull(dto, "用户信息不能为空");
    // ...
}
```

### 10.4 数据库操作

```java
// ✅ 使用 LambdaQueryWrapper（类型安全）
LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(User::getUsername, username)
       .gt(User::getAge, 18)
       .orderByDesc(User::getCreateTime);

// ❌ 避免使用字符串（容易出错）
QueryWrapper<User> wrapper = new QueryWrapper<>();
wrapper.eq("username", username);  // 字段名可能写错
```

### 10.5 性能优化

```java
// ✅ 批量插入
public void batchInsert(List<User> users) {
    // 使用 MyBatis-Plus 批量插入
    userService.saveBatch(users, 1000);  // 每批 1000 条
}

// ✅ 使用缓存
@Cacheable(value = "user", key = "#id")
public User getUserById(Long id) {
    return userMapper.selectById(id);
}

// ✅ 异步处理
@Async
public void sendEmail(String to, String subject, String content) {
    // 发送邮件
}
```

---

## 11. 代码审查清单

### 11.1 基础检查
- [ ] 代码格式化（符合 Google Java Style）
- [ ] 无编译警告
- [ ] 无 SonarLint 问题
- [ ] 无硬编码的配置信息
- [ ] 无敏感信息（密码、密钥等）

### 11.2 命名检查
- [ ] 类名符合规范（PascalCase）
- [ ] 方法名符合规范（camelCase，动词开头）
- [ ] 变量名有意义，不使用 a、b、c 等
- [ ] 常量使用 UPPER_SNAKE_CASE

### 11.3 代码质量
- [ ] 方法长度不超过 50 行
- [ ] 类文件不超过 500 行
- [ ] 单个方法参数不超过 5 个
- [ ] 避免过深的嵌套（不超过 3 层）
- [ ] 没有重复代码

### 11.4 异常处理
- [ ] 不吞掉异常
- [ ] 使用具体的异常类型
- [ ] 记录异常日志
- [ ] 全局异常处理配置正确

### 11.5 日志规范
- [ ] 使用正确的日志级别
- [ ] 使用占位符而不是字符串拼接
- [ ] 不记录敏感信息
- [ ] 重要操作有日志记录

### 11.6 数据库操作
- [ ] SQL 防注入
- [ ] 使用参数化查询
- [ ] 合理使用事务
- [ ] 避免 N+1 查询问题

### 11.7 性能考虑
- [ ] 大数据量使用分页
- [ ] 合理使用缓存
- [ ] 避免循环中调用数据库
- [ ] 异步处理耗时操作

### 11.8 安全检查
- [ ] 输入验证
- [ ] 权限验证
- [ ] 密码加密
- [ ] 防止 SQL 注入
- [ ] 防止 XSS 攻击

---

## 📚 参考资源

- [Alibaba Java 开发手册](https://github.com/alibaba/p3c)
- [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html)
- [MyBatis-Plus 官方文档](https://baomidou.com/)
- [Spring Boot 官方文档](https://spring.io/projects/spring-boot)
- [Lombok 官方文档](https://projectlombok.org/)

---

**文档版本**: v1.0  
**更新时间**: 2025-10-15  
**适用项目**: business-integration（后端服务）

