package com.business.integration.service;

import com.business.integration.service.AsyncConversionService.ConversionProgress;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * WebSocket 消息服务
 *
 * 通过 WebSocket 实时推送转换进度
 * 特性：
 *  - 实时进度推送
 *  - 错误通知
 *  - 完成通知
 *  - 客户端订阅
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class WebSocketMessageService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 发送进度更新消息
     *
     * @param taskId 任务 ID
     * @param progress 进度信息
     */
    public void sendProgressUpdate(String taskId, ConversionProgress progress) {
        try {
            ProgressMessage message = new ProgressMessage();
            message.setTaskId(taskId);
            message.setStatus(progress.getStatus());
            message.setProgressPercentage(progress.getProgressPercentage());
            message.setMessage(progress.getMessage());
            message.setElapsedSeconds(progress.getElapsedSeconds());
            message.setTimestamp(LocalDateTime.now().format(TIME_FORMATTER));

            // 发送到所有订阅了此任务的客户端
            messagingTemplate.convertAndSend(
                "/topic/conversion-progress/" + taskId,
                message
            );

            log.debug("📡 发送进度消息: task={}, progress={}%", taskId, progress.getProgressPercentage());

        } catch (Exception e) {
            log.error("❌ 发送进度消息失败: {}", taskId, e);
        }
    }

    /**
     * 发送错误消息
     */
    public void sendError(String taskId, String errorMessage) {
        try {
            ErrorMessage message = new ErrorMessage();
            message.setTaskId(taskId);
            message.setStatus("FAILED");
            message.setError(errorMessage);
            message.setTimestamp(LocalDateTime.now().format(TIME_FORMATTER));

            messagingTemplate.convertAndSend(
                "/topic/conversion-progress/" + taskId,
                message
            );

            log.error("📡 发送错误消息: task={}, error={}", taskId, errorMessage);

        } catch (Exception e) {
            log.error("❌ 发送错误消息失败", e);
        }
    }

    /**
     * 发送完成消息
     */
    public void sendCompleted(String taskId, String resultMessage) {
        try {
            CompletionMessage message = new CompletionMessage();
            message.setTaskId(taskId);
            message.setStatus("COMPLETED");
            message.setMessage(resultMessage);
            message.setProgressPercentage(100);
            message.setTimestamp(LocalDateTime.now().format(TIME_FORMATTER));

            messagingTemplate.convertAndSend(
                "/topic/conversion-progress/" + taskId,
                message
            );

            log.info("📡 发送完成消息: task={}", taskId);

        } catch (Exception e) {
            log.error("❌ 发送完成消息失败", e);
        }
    }

    /**
     * 发送消息给特定用户
     */
    public void sendToUser(String userId, String message, String destination) {
        try {
            messagingTemplate.convertAndSendToUser(
                userId,
                destination,
                message
            );

            log.debug("📡 发送用户消息: user={}", userId);

        } catch (Exception e) {
            log.error("❌ 发送用户消息失败", e);
        }
    }

    /**
     * 进度消息
     */
    public static class ProgressMessage {
        public String taskId;
        public String status;
        public int progressPercentage;
        public String message;
        public long elapsedSeconds;
        public String timestamp;

        public ProgressMessage() {}

        public ProgressMessage(String taskId, String status, int progressPercentage, 
                             String message, long elapsedSeconds, String timestamp) {
            this.taskId = taskId;
            this.status = status;
            this.progressPercentage = progressPercentage;
            this.message = message;
            this.elapsedSeconds = elapsedSeconds;
            this.timestamp = timestamp;
        }

        // Getters and Setters
        public String getTaskId() { return taskId; }
        public void setTaskId(String taskId) { this.taskId = taskId; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public int getProgressPercentage() { return progressPercentage; }
        public void setProgressPercentage(int progressPercentage) { this.progressPercentage = progressPercentage; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public long getElapsedSeconds() { return elapsedSeconds; }
        public void setElapsedSeconds(long elapsedSeconds) { this.elapsedSeconds = elapsedSeconds; }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }

    /**
     * 错误消息
     */
    public static class ErrorMessage {
        public String taskId;
        public String status;
        public String error;
        public String timestamp;

        public ErrorMessage() {}

        public String getTaskId() { return taskId; }
        public void setTaskId(String taskId) { this.taskId = taskId; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getError() { return error; }
        public void setError(String error) { this.error = error; }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }

    /**
     * 完成消息
     */
    public static class CompletionMessage {
        public String taskId;
        public String status;
        public String message;
        public int progressPercentage;
        public String timestamp;

        public CompletionMessage() {}

        public String getTaskId() { return taskId; }
        public void setTaskId(String taskId) { this.taskId = taskId; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public int getProgressPercentage() { return progressPercentage; }
        public void setProgressPercentage(int progressPercentage) { this.progressPercentage = progressPercentage; }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }
}
