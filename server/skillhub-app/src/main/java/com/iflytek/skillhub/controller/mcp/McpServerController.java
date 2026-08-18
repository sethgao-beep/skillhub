package com.iflytek.skillhub.controller.mcp;

import com.iflytek.skillhub.dto.mcp.McpRequest;
import com.iflytek.skillhub.dto.mcp.McpResponse;
import com.iflytek.skillhub.service.mcp.McpToolHandlerService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import java.io.IOException;

@RestController
@RequestMapping("/api/v1/mcp")
public class McpServerController {

    private final McpConnectionManager connectionManager;
    private final McpToolHandlerService toolHandlerService;

    public McpServerController(McpConnectionManager connectionManager, McpToolHandlerService toolHandlerService) {
        this.connectionManager = connectionManager;
        this.toolHandlerService = toolHandlerService;
    }

    @GetMapping(value = "/sse", produces = "text/event-stream")
    public SseEmitter connect(HttpServletRequest request) throws IOException {
        String sessionId = UUID.randomUUID().toString();
        SseEmitter emitter = new SseEmitter(-1L);
        connectionManager.add(sessionId, emitter);
        
        String contextPath = request.getContextPath();
        String prefix = (contextPath == null) ? "" : contextPath;
        String postUrl = prefix + "/api/v1/mcp/message?sessionId=" + sessionId;
        
        emitter.send(SseEmitter.event().name("endpoint").data(postUrl));
        
        return emitter;
    }

    @PostMapping("/message")
    public void handleMessage(@RequestParam String sessionId, 
                              @RequestBody McpRequest request,
                              @RequestAttribute(value = "userId", required = false) String userId,
                              @RequestAttribute(value = "userNsRoles", required = false) java.util.Map<Long, com.iflytek.skillhub.domain.namespace.NamespaceRole> userNsRoles) {
        McpResponse response = toolHandlerService.handle(request, userId, userNsRoles);
        if (response != null) {
            connectionManager.send(sessionId, response);
        }
    }
}
