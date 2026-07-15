package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.common.util.SecurityUtils;
import com.business.integration.service.ParentStudentService;
import com.business.integration.vo.ParentInfoVO;
import com.business.integration.vo.StudentBindCodeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生端绑定码相关接口
 */
@RestController
@RequestMapping("/api/student")
@Tag(name = "学生绑定码", description = "学生生成绑定码与家长列表接口")
@RequiredArgsConstructor
@Slf4j
public class StudentBindController {

    private final ParentStudentService parentStudentService;

    @PostMapping("/bind-code/generate")
    @Operation(summary = "生成绑定码", description = "学生生成新的绑定码（有效期5分钟）")
    public Result<StudentBindCodeVO> generateBindCode() {
        String studentId = SecurityUtils.getCurrentUserId();
        log.info("学生生成绑定码, studentId={}", studentId);
        StudentBindCodeVO vo = parentStudentService.generateBindCode(studentId);
        return Result.success(vo);
    }

    @GetMapping("/bind-code/current")
    @Operation(summary = "获取当前有效绑定码", description = "获取学生当前未过期的绑定码")
    public Result<StudentBindCodeVO> getCurrentBindCode() {
        String studentId = SecurityUtils.getCurrentUserId();
        log.info("查询当前绑定码, studentId={}", studentId);
        StudentBindCodeVO vo = parentStudentService.getCurrentBindCode(studentId);
        return Result.success(vo);
    }

    @GetMapping("/parents")
    @Operation(summary = "获取已关联家长列表", description = "学生查看已绑定的家长信息")
    public Result<List<ParentInfoVO>> listParents() {
        String studentId = SecurityUtils.getCurrentUserId();
        log.info("查询学生已关联家长列表, studentId={}", studentId);
        List<ParentInfoVO> list = parentStudentService.listParentsForStudent(studentId);
        return Result.success(list);
    }
}


