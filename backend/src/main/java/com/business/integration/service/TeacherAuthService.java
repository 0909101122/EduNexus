package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.common.utils.JwtUtil;
import com.business.integration.dto.LoginRequest;
import com.business.integration.dto.LoginResponse;
import com.business.integration.entity.SysUser;
import com.business.integration.entity.TeacherAccount;
import com.business.integration.mapper.UserMapper;
import com.business.integration.mapper.TeacherAccountMapper;
import com.business.integration.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 教师端认证服务类
 * 只使用 teacher_account 表进行认证
 *
 * @author 业务集成团队
 * @since 2025-12-25
 */
@Service
@Slf4j
public class TeacherAuthService {

  @Autowired
  private TeacherAccountMapper teacherAccountMapper;

  @Autowired
  private UserMapper userMapper;

  @Autowired
  private JwtUtil jwtUtil;

  /**
   * 教师端登录 - 只使用 teacher_account 表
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

    // 只查找 teacher_account 表
    LambdaQueryWrapper<TeacherAccount> taWrapper = new LambdaQueryWrapper<>();
    taWrapper.eq(TeacherAccount::getUsername, request.getUsername());
    TeacherAccount ta = teacherAccountMapper.selectOne(taWrapper);

    // teacher_account 必须存在
    if (ta == null) {
      log.warn("教师端登录失败：teacher_account 不存在 - {}", request.getUsername());
      throw new BusinessException("用户不存在");
    }

    // 检查账户是否启用
    if (ta.getEnabled() == null || ta.getEnabled() != 1) {
      log.warn("教师端登录失败：账户已禁用 - {}", request.getUsername());
      throw new BusinessException("账户已被禁用");
    }

    log.info("教师端验证用户：{}", request.getUsername());

    // 明文密码比对
    if (ta.getPassword() == null || !ta.getPassword().equals(request.getPassword())) {
      log.warn("教师端密码不匹配 - {}", request.getUsername());
      throw new BusinessException("用户名或密码错误");
    }

    // 同步到 sys_user（确保系统内用户一致性）
    SysUser user = null;
    try {
      LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysUser::getUsername, ta.getUsername());
      user = userMapper.selectOne(wrapper);

      if (user == null) {
        // 创建 sys_user
        SysUser newUser = new SysUser();
        newUser.setUsername(ta.getUsername());
        newUser.setPassword(BCrypt.hashpw(request.getPassword())); // BCrypt加密存储
        newUser.setRealName(ta.getDisplayName());
        newUser.setUserType("BUSINESS"); // 教师端用户默认为 BUSINESS 类型
        newUser.setStatus("ACTIVE");
        newUser.setCreatedTime(LocalDateTime.now());
        userMapper.insert(newUser);
        user = newUser;
        log.info("已为教师端用户创建 sys_user: {}", ta.getUsername());
      } else {
        // 更新现有用户信息
        user.setRealName(ta.getDisplayName());
        user.setUpdatedTime(LocalDateTime.now());
        userMapper.updateById(user);
      }
    } catch (Exception ex) {
      log.error("同步 teacher_account 到 sys_user 失败", ex);
      throw new BusinessException("登录失败，请稍后重试");
    }

    // 生成JWT token
    String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getUserType());

    LoginResponse response = new LoginResponse();
    response.setAccessToken(token);
    response.setUserType(user.getUserType());

    log.info("教师端登录成功：{}", request.getUsername());
    return response;
  }

  /**
   * 获取教师端用户信息
   */
  public UserVO getUserInfo(String token) {
    log.info("获取教师端用户信息");

    // 从JWT token中解析用户信息
    // 这里需要实现JWT解析逻辑，或者通过SecurityContext获取当前用户信息
    // 暂时返回一个基本的UserVO，实际应该从数据库或缓存中获取

    UserVO userVO = new UserVO();
    // TODO: 实现完整的用户信息获取逻辑
    // 这里应该从数据库或缓存中获取用户的详细信息
    // 包括用户名、姓名、角色、权限等

    return userVO;
  }

  /**
   * 获取教师端用户权限码
   */
  public String[] getAccessCodes(String token) {
    log.info("获取教师端用户权限码");
    // 教师端用户暂时返回空权限码数组
    // TODO: 根据教师用户的角色返回相应的权限码
    return new String[0];
  }

  /**
   * 教师端用户刷新token
   */
  public String refreshToken(String token) {
    log.info("教师端用户刷新token");
    // TODO: 实现token刷新逻辑
    // 这里应该验证旧token的有效性，然后生成新的token
    return token; // 暂时返回原token
  }

  /**
   * 教师端用户退出登录
   */
  public void logout(String token) {
    log.info("教师端用户退出登录");
    // TODO: 实现退出登录逻辑
    // 这里可以清理用户的会话信息、缓存等
  }

  /**
   * 更新教师端用户信息
   */
  public UserVO updateProfile(String token, com.business.integration.dto.UpdateProfileRequest request) {
    log.info("更新教师端用户信息");
    // TODO: 实现用户信息更新逻辑
    return new UserVO();
  }

  /**
   * 修改教师端用户密码
   */
  public void changePassword(String token, com.business.integration.dto.ChangePasswordRequest request) {
    log.info("修改教师端用户密码");
    // TODO: 实现密码修改逻辑
  }
}
