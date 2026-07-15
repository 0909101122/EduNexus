package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.challenge.ChallengeMapQueryDTO;
import com.business.integration.dto.challenge.ChallengeStageStartDTO;
import com.business.integration.dto.challenge.ChallengeStageStartResponse;
import com.business.integration.dto.challenge.ChallengeStageSubmitDTO;
import com.business.integration.service.ChallengeService;
import com.business.integration.vo.ChallengeMapVO;
import com.business.integration.vo.ChallengeStageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 闯关模式接口
 */
@RestController
@RequestMapping("/api/challenge")
@Tag(name = "闯关模式")
@RequiredArgsConstructor
public class ChallengeController {

    private final ChallengeService challengeService;

    @GetMapping("/maps")
    @Operation(summary = "获取闯关地图列表")
    public Result<List<ChallengeMapVO>> listMaps(@Valid ChallengeMapQueryDTO dto) {
        return Result.success(challengeService.listMaps(dto));
    }

    @GetMapping("/maps/{mapId}/stages")
    @Operation(summary = "获取关卡列表")
    public Result<List<ChallengeStageVO>> listStages(@PathVariable String mapId,
                                                     @RequestParam String studentId) {
        return Result.success(challengeService.listStages(mapId, studentId));
    }

    @PostMapping("/stages/{id}/start")
    @Operation(summary = "开始关卡")
    public Result<ChallengeStageStartResponse> startStage(@PathVariable String id,
                                                           @Valid @RequestBody ChallengeStageStartDTO dto) {
        return Result.success(challengeService.startStage(id, dto));
    }

    @PostMapping("/stages/{id}/submit")
    @Operation(summary = "提交关卡结果")
    public Result<ChallengeStageVO> submitStage(@PathVariable String id,
                                                @Valid @RequestBody ChallengeStageSubmitDTO dto) {
        return Result.success(challengeService.submitStage(id, dto));
    }
}

