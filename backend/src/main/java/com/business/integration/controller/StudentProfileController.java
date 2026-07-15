package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.common.utils.JwtUtil;
import com.business.integration.dto.UpdateProfileDTO;
import com.business.integration.service.UserService;
import com.business.integration.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 学生个人信息 Controller
 *
 * @author AI
 * @since 2025-10-21
 */
@RestController
@RequestMapping("/student/profile")
@Tag(name = "学生个人信息", description = "学生个人信息管理")
@Slf4j
public class StudentProfileController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取当前学生信息
     */
    @GetMapping
    @Operation(summary = "获取学生信息", description = "获取当前登录学生的个人信息")
    public Result<UserVO> getProfile(
            @RequestParam(required = false) String studentId,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        
        try {
            // 优先使用 URL 参数中的 studentId（开发测试模式）
            if (studentId == null || studentId.trim().isEmpty()) {
                if (authorization != null && !authorization.trim().isEmpty() && authorization.length() > 7) {
                    try {
                        String token = authorization.replace("Bearer ", "");
                        studentId = jwtUtil.getUserIdFromToken(token);
                    } catch (Exception e) {
                        log.warn("JWT 解析失败，使用测试 studentId: {}", e.getMessage());
                        studentId = "test-student-001";
                    }
                } else {
                    // 默认使用测试 ID
                    studentId = "test-student-001";
                }
            }
            
            log.info("========== 获取学生信息：studentId={} ==========", studentId);
            UserVO user = userService.getUserById(studentId);
            return Result.success(user);
        } catch (Exception e) {
            log.error("获取学生信息失败", e);
            return Result.fail("获取学生信息失败：" + e.getMessage());
        }
    }

    /**
     * 更新学生个人信息（年级、教材等）
     */
    @PutMapping
    @Operation(summary = "更新学生信息", description = "更新学生的年级、教材等个人信息")
    public Result<UserVO> updateProfile(
            @RequestParam(required = false) String studentId,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody UpdateProfileDTO dto) {
        
        try {
            // 优先使用 URL 参数中的 studentId（开发测试模式）
            if (studentId == null || studentId.trim().isEmpty()) {
                if (authorization != null && !authorization.trim().isEmpty() && authorization.length() > 7) {
                    try {
                        String token = authorization.replace("Bearer ", "");
                        studentId = jwtUtil.getUserIdFromToken(token);
                    } catch (Exception e) {
                        log.warn("JWT 解析失败，使用测试 studentId: {}", e.getMessage());
                        studentId = "test-student-001";
                    }
                } else {
                    // 默认使用测试 ID
                    studentId = "test-student-001";
                }
            }
            
            log.info("========== 更新学生信息：studentId={}, grade={}, textbook={}, semester={} ==========", 
                    studentId, dto.getGrade(), dto.getTextbook(), dto.getSemester());
            
            UserVO user = userService.updateStudentProfile(studentId, dto);
            return Result.success("更新成功", user);
        } catch (Exception e) {
            log.error("更新学生信息失败", e);
            return Result.fail("更新学生信息失败：" + e.getMessage());
        }
    }
}

