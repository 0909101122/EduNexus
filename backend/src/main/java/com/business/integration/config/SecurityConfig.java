package com.business.integration.config;

import com.business.integration.filter.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security 配置类
 *
 * @author 业务集成团队
 * @since 2025-10-17
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Autowired
  private JwtAuthenticationFilter jwtAuthenticationFilter;

  @Value("${spring.profiles.active:dev}")
  private String activeProfile;

  /**
   * 密码编码器
   */
  @Bean
  public BCryptPasswordEncoder bCryptPasswordEncoder() {
    return new BCryptPasswordEncoder();
  }

  /**
   * Security 过滤链配置
   */
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        // 禁用 CSRF（因为是前后端分离，使用 JWT）
        .csrf(csrf -> csrf.disable())
        
        // 配置会话管理为无状态（使用 JWT，不使用 Session）
        .sessionManagement(session -> 
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        
        // 配置授权规则
        .authorizeHttpRequests(authz -> authz
            // ✅ 允许无需认证访问上传的文件（图片、PDF 等）
            .requestMatchers("/uploads/**").permitAll()
            
            // 允许公开访问认证相关接口
            .requestMatchers("/auth/**").permitAll()
            .requestMatchers("/api/auth/**").permitAll()
            .requestMatchers("/api/teacher/auth/**").permitAll()

            // 允许公开访问学校、科目、教师列表（登录页面需要）
            .requestMatchers("/api/schools/**").permitAll()
            .requestMatchers("/api/subjects/**").permitAll()
            .requestMatchers("/api/teachers/list").permitAll()

            // 允许访问 Swagger 文档
            .requestMatchers("/swagger-ui/**", "/swagger-ui.html").permitAll()
            .requestMatchers("/v3/api-docs/**").permitAll()
            .requestMatchers("/doc.html/**").permitAll()
            .requestMatchers("/webjars/**").permitAll()
            .requestMatchers("/favicon.ico").permitAll()
            
            // ⚠️ 临时放行：数据同步接口（同步完成后记得删除这行）
            .requestMatchers("/api/neo4j/question/sync/**").permitAll()
            
            // ⚠️ 临时放行：填空题初始化接口（初始化完成后删除）
            .requestMatchers("/api/question-bank/init-fill-blank-metadata").permitAll()
            
            // ⚠️ 临时放行：学生端 API（开发测试用）
            .requestMatchers("/student/**").permitAll()
            .requestMatchers("/api/student/**").permitAll()
            .requestMatchers("/api/practice/**").permitAll()

            // ⚠️ 临时放行：家长端家长-学生关联接口（联调完成后可按角色收紧）
            .requestMatchers("/api/parent/**").permitAll()
            
            // ⚠️ 临时放行：AI 智能出题 API（开发测试用）
            .requestMatchers("/api/question-generate/**").permitAll()
            
            // ⚠️ 临时放行：题库查询 API（测试页面用，可按录入时间查询昨日题目）
            .requestMatchers("/api/question-bank/**").permitAll()
            
            // 其他所有请求都需要认证
            .anyRequest().authenticated()
        )
        
        // 禁用 HTTP Basic 认证
        .httpBasic(basic -> basic.disable())
        
        // 禁用表单登录
        .formLogin(form -> form.disable())
        
        // 配置 X-Frame-Options
        // 开发环境：禁用（允许跨域 iframe，方便前端开发服务器预览文件）
        // 生产环境：SAMEORIGIN（只允许同源 iframe）
        .headers(headers -> {
            if ("dev".equals(activeProfile)) {
                // 开发环境：完全禁用 X-Frame-Options
                headers.frameOptions(frameOptions -> frameOptions.disable());
            } else {
                // 生产环境：只允许同源
                headers.frameOptions(frameOptions -> frameOptions.sameOrigin());
            }
        })
        
        // 在 UsernamePasswordAuthenticationFilter 之前添加 JWT 过滤器
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }
}

