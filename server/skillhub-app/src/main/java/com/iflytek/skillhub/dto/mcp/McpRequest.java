package com.iflytek.skillhub.dto.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpRequest(
        String jsonrpc,
        Object id,
        String method,
        Map<String, Object> params
) {
}
