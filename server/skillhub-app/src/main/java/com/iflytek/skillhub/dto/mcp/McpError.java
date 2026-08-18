package com.iflytek.skillhub.dto.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpError(
        int code,
        String message,
        Object data
) {
}
