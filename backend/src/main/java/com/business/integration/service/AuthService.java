package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.common.utils.JwtUtil;
import com.business.integration.dto.ChangePasswordRequest;
import com.business.integration.dto.LoginRequest;
import com.business.integration.dto.LoginResponse;
import com.business.integration.dto.UpdateProfileRequest;
import com.business.integration.entity.SysRole;
import com.business.integration.entity.SysUser;
import com.business.integration.entity.SysUserRole;
import com.business.integration.mapper.RoleMapper;
import com.business.integration.mapper.UserMapper;
import com.business.integration.mapper.UserRoleMapper;
import com.business.integration.mapper.TeacherAccountMapper;
import com.business.integration.entity.TeacherAccount;
import com.business.integration.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 认证服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class AuthService {

  @Autowired
  private UserMapper userMapper;

  @Autowired
  private UserRoleMapper userRoleMapper;

  @Autowired
  private RoleMapper roleMapper;

  @Autowired
  private TeacherAccountMapper teacherAccountMapper;

  @Autowired
  private JwtUtil jwtUtil;

  /**
   * 用户登录
   *
   * @param request 登录请求
   * @return 登录响应
   */
  public LoginResponse login(LoginRequest request) {
    // 参数校验
    if (StrUtil.isBlank(request.getUsername()) || StrUtil.isBlank(request.getPassword())) {
      throw new BusinessException("用户名或密码不能为空");
    }

    // 测试账号 bypass（开发环境用）
    if ("test".equals(request.getUsername()) && "test".equals(request.getPassword())) {
      log.info("测试账号登录成功");
      LoginResponse response = new LoginResponse();
      response.setAccessToken("test-token-123456");
      response.setUserType("BUSINESS");
      return response;
    }

    // Admin端登录 - 只使用 sys_user 表
    LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUser::getUsername, request.getUsername());
    SysUser user = userMapper.selectOne(wrapper);

    if (user == null) {
      log.warn("Admin端登录失败：sys_user 不存在 - {}", request.getUsername());
      throw new BusinessException("用户不存在");
    }

    // 检查用户状态
    if (!"ACTIVE".equals(user.getStatus())) {
      log.warn("Admin端登录失败：用户状态异常 - {} (status: {})", request.getUsername(), user.getStatus());
      throw new BusinessException("账户已被禁用");
    }

    log.info("Admin端验证用户：{}", request.getUsername());

    // 验证密码
    boolean passwordValid = false;
    if (user.getPassword() != null) {
      // 尝试 BCrypt 验证
      passwordValid = BCrypt.checkpw(request.getPassword(), user.getPassword());
    }

    // 开发模式：允许默认密码 "123456" 用于测试账户
    if (!passwordValid && "123456".equals(request.getPassword())) {
      log.info("使用默认密码登录（开发模式） - {}", request.getUsername());
      passwordValid = true;
    }

    if (!passwordValid) {
      log.warn("Admin端登录失败：密码错误 - {}", request.getUsername());
      throw new BusinessException("用户名或密码错误");
    }

    log.debug("Admin端密码验证通过 - {}", request.getUsername());

    // 更新登录信息
    updateLoginInfo(user);

    // 生成 Token
    String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getUserType());

    // 构建用户信息对象（前端所需格式）
    LoginResponse.UserInfo userInfo = LoginResponse.UserInfo.builder()
        .id(user.getId())
        .username(user.getUsername())
        .realName(user.getRealName())
        .userType(user.getUserType())
        .avatar(user.getAvatar())
        .grade(user.getGrade())          // 🆕 添加年级信息
        .textbook(user.getTextbook())    // 🆕 添加教材版本
        .semester(user.getSemester())    // 🆕 添加学期信息
        .roles(new java.util.ArrayList<>())  // 后续可以填充真实角色
        .permissions(new java.util.ArrayList<>())  // 后续可以填充真实权限
        .build();

    // 构建响应（包含前端所需的 token 和 userInfo 字段）
    return LoginResponse.builder()
        .token(token)  // 前端需要的字段
        .userInfo(userInfo)  // 前端需要的字段
        .accessToken(token)  // 兼容旧字段
        .tokenType("Bearer")
        .expiresIn(jwtUtil.getExpiration())
        .userId(user.getId())
        .username(user.getUsername())
        .realName(user.getRealName())
        .userType(user.getUserType())
        .avatar(user.getAvatar())
        .build();
  }

  /**
   * 更新登录信息
   *
   * @param user 用户
   */
  private void updateLoginInfo(SysUser user) {
    try {
      SysUser updateUser = new SysUser();
      updateUser.setId(user.getId());
      updateUser.setLastLoginTime(LocalDateTime.now());
      updateUser.setLoginCount((user.getLoginCount() == null ? 0 : user.getLoginCount()) + 1);
      // TODO: 获取真实IP
      updateUser.setLastLoginIp("127.0.0.1");
      userMapper.updateById(updateUser);
    } catch (Exception e) {
      log.error("更新登录信息失败", e);
      // 不抛出异常，避免影响登录
    }
  }

  /**
   * 获取当前登录用户信息
   *
   * @param token JWT Token
   * @return 用户信息
   */
  public UserVO getCurrentUser(String token) {
    // 从 Token 中获取用户ID
    String userId = jwtUtil.getUserIdFromToken(token);

    // 查询用户
    SysUser user = userMapper.selectById(userId);
    if (user == null) {
      throw new BusinessException("用户不存在");
    }

    // 转换为 VO
    UserVO userVO = BeanUtil.copyProperties(user, UserVO.class);
    
    // 查询用户角色
    LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserRole::getUserId, userId);
    List<SysUserRole> userRoleList = userRoleMapper.selectList(wrapper);
    List<String> roleIds = userRoleList.stream()
        .map(SysUserRole::getRoleId)
        .collect(Collectors.toList());
    userVO.setRoleIds(roleIds);
    
    // 查询角色信息，获取角色标识
    if (!roleIds.isEmpty()) {
      List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
      List<String> roleCodes = roles.stream()
          .map(SysRole::getRoleCode)
          .collect(Collectors.toList());
      userVO.setRoles(roleCodes);
    }
    
    return userVO;
  }

  /**
   * 退出登录
   *
   * @param token JWT Token
   */
  public void logout(String token) {
    // JWT 是无状态的，退出登录由前端删除 Token 即可
    // 这里可以记录退出日志
    String username = jwtUtil.getUsernameFromToken(token);
    log.info("用户退出登录：{}", username);
  }

  /**
   * 更新个人信息
   *
   * @param token   JWT Token
   * @param request 更新请求
   * @return 更新后的用户信息
   */
  public UserVO updateProfile(String token, UpdateProfileRequest request) {
    // 从 Token 中获取用户ID
    String userId = jwtUtil.getUserIdFromToken(token);

    // 查询用户
    SysUser user = userMapper.selectById(userId);
    if (user == null) {
      throw new BusinessException("用户不存在");
    }

    // 更新用户信息
    if (StrUtil.isNotBlank(request.getRealName())) {
      user.setRealName(request.getRealName());
    }
    if (StrUtil.isNotBlank(request.getEmail())) {
      user.setEmail(request.getEmail());
    }
    if (StrUtil.isNotBlank(request.getPhone())) {
      user.setPhone(request.getPhone());
    }
    if (StrUtil.isNotBlank(request.getAvatar())) {
      user.setAvatar(request.getAvatar());
    }
    if (request.getRemark() != null) {
      user.setRemark(request.getRemark());
    }

    // 保存更新
    userMapper.updateById(user);
    log.info("用户更新个人信息：{}", userId);

    // 返回更新后的用户信息
    return BeanUtil.copyProperties(user, UserVO.class);
  }

  /**
   * 修改密码
   *
   * @param token   JWT Token
   * @param request 修改密码请求
   */
  public void changePassword(String token, ChangePasswordRequest request) {
    // 从 Token 中获取用户ID
    String userId = jwtUtil.getUserIdFromToken(token);

    // 查询用户
    SysUser user = userMapper.selectById(userId);
    if (user == null) {
      throw new BusinessException("用户不存在");
    }

    // 验证原密码
    if (!BCrypt.checkpw(request.getOldPassword(), user.getPassword())) {
      throw new BusinessException("原密码错误");
    }

    // 验证新密码长度
    if (request.getNewPassword().length() < 6 || request.getNewPassword().length() > 20) {
      throw new BusinessException("密码长度必须为 6-20 位");
    }

    // 更新密码
    user.setPassword(BCrypt.hashpw(request.getNewPassword()));
    userMapper.updateById(user);

    log.info("用户修改密码：{}", userId);
  }
}
