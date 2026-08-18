package com.iflytek.skillhub.dto.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpTool(
        String name,
        String description,
        Map<String, Object> inputSchema
) {
}
