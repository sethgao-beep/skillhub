package com.iflytek.skillhub.dto.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record McpToolCallResult(
        List<McpContent> content,
        Boolean isError
) {
}
