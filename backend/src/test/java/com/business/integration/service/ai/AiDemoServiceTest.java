package com.business.integration.service.ai;

import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.ai.AiDemoRequestDTO;
import com.business.integration.vo.ai.AiDemoVO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiDemoServiceTest {

    @Test
    void shouldRejectRequestWhenAiServiceIsDisabled() {
        AiServiceClient client = mock(AiServiceClient.class);
        when(client.isEnabled()).thenReturn(false);
        AiDemoService service = new AiDemoService(client);

        AiDemoRequestDTO request = new AiDemoRequestDTO();
        request.setMarkdown("1. 测试题");

        BusinessException exception = assertThrows(BusinessException.class, () -> service.run(request));
        assertEquals(503, exception.getCode());
    }

    @Test
    void shouldConvertPythonResponseToBusinessVo() {
        AiServiceClient client = mock(AiServiceClient.class);
        when(client.isEnabled()).thenReturn(true);

        AiServiceClient.AiDemoResponse response = new AiServiceClient.AiDemoResponse();
        response.setSuccess(true);
        response.setMessage("completed");
        response.setProcessing_mode("rule_demo");
        response.setPersistence_payload(Map.of("write_policy", "confirm_before_persist"));
        response.setManual_review_required(true);
        when(client.runDemo(any())).thenReturn(response);

        AiDemoService service = new AiDemoService(client);
        AiDemoRequestDTO request = new AiDemoRequestDTO();
        request.setMarkdown("1. 测试题");

        AiDemoVO result = service.run(request);
        assertTrue(result.isSuccess());
        assertEquals("rule_demo", result.getProcessingMode());
        assertEquals("confirm_before_persist", result.getPersistencePayload().get("write_policy"));
    }
}
