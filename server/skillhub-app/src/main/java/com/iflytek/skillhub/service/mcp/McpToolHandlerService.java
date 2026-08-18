package com.iflytek.skillhub.service.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iflytek.skillhub.auth.rbac.PlatformPrincipal;
import com.iflytek.skillhub.compat.ClawHubCompatAppService;
import com.iflytek.skillhub.compat.dto.ClawHubResolveResponse;
import com.iflytek.skillhub.compat.dto.ClawHubSearchResponse;
import com.iflytek.skillhub.domain.namespace.NamespaceRole;
import com.iflytek.skillhub.domain.skill.service.SkillDownloadService;
import com.iflytek.skillhub.domain.skill.service.SkillPublishService;
import com.iflytek.skillhub.domain.skill.SkillVisibility;
import com.iflytek.skillhub.domain.skill.validation.PackageEntry;
import com.iflytek.skillhub.dto.mcp.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class McpToolHandlerService {
    
    private final ClawHubCompatAppService compatAppService;
    private final SkillDownloadService skillDownloadService;
    private final SkillPublishService skillPublishService;
    private final ObjectMapper objectMapper;

    public McpToolHandlerService(ClawHubCompatAppService compatAppService,
                                 SkillDownloadService skillDownloadService,
                                 SkillPublishService skillPublishService,
                                 ObjectMapper objectMapper) {
        this.compatAppService = compatAppService;
        this.skillDownloadService = skillDownloadService;
        this.skillPublishService = skillPublishService;
        this.objectMapper = objectMapper;
    }

    public McpResponse handle(McpRequest request, String userId, Map<Long, NamespaceRole> userNsRoles) {
        if ("initialize".equals(request.method())) {
            return McpResponse.success(request.id(), Map.of(
                "protocolVersion", "2024-11-05",
                "capabilities", Map.of("tools", Map.of()),
                "serverInfo", Map.of("name", "skillhub-mcp", "version", "1.0.0")
            ));
        } else if ("notifications/initialized".equals(request.method())) {
            return null; // Notification, no response
        } else if ("tools/list".equals(request.method())) {
            return handleToolsList(request);
        } else if ("tools/call".equals(request.method())) {
            return handleToolsCall(request, userId, userNsRoles);
        }
        
        return McpResponse.error(request.id(), -32601, "Method not found: " + request.method());
    }

    private McpResponse handleToolsList(McpRequest request) {
        McpTool searchTool = new McpTool(
            "search_skills",
            "Search for skills in the SkillHub registry",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "query", Map.of("type", "string", "description", "Search query")
                ),
                "required", List.of("query")
            )
        );
        McpTool metadataTool = new McpTool(
            "get_skill_metadata",
            "Get metadata for a specific skill",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "slug", Map.of("type", "string", "description", "The canonical slug of the skill (e.g. @global/my-skill)")
                ),
                "required", List.of("slug")
            )
        );
        McpTool readTool = new McpTool(
            "read_skill_content",
            "Read the actual SKILL.md content of a skill to use it in context",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "slug", Map.of("type", "string", "description", "The canonical slug of the skill (e.g. @global/my-skill)")
                ),
                "required", List.of("slug")
            )
        );
        McpTool publishTool = new McpTool(
            "publish_skill",
            "Publish a new skill to SkillHub",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "namespace", Map.of("type", "string", "description", "The namespace to publish to (e.g. global)"),
                    "content", Map.of("type", "string", "description", "The complete text content of SKILL.md")
                ),
                "required", List.of("namespace", "content")
            )
        );
        return McpResponse.success(request.id(), new McpToolListResult(List.of(searchTool, metadataTool, readTool, publishTool)));
    }

    private McpResponse handleToolsCall(McpRequest request, String userId, Map<Long, NamespaceRole> userNsRoles) {
        String name = (String) request.params().get("name");
        Map<String, Object> arguments = (Map<String, Object>) request.params().get("arguments");

        try {
            if ("search_skills".equals(name)) {
                String query = (String) arguments.get("query");
                ClawHubSearchResponse res = compatAppService.search(query, 0, 10, userId, userNsRoles);
                String json = objectMapper.writeValueAsString(res);
                return McpResponse.success(request.id(), new McpToolCallResult(List.of(new McpContent("text", json)), false));
            } else if ("get_skill_metadata".equals(name)) {
                String slug = (String) arguments.get("slug");
                ClawHubResolveResponse res = compatAppService.resolve(slug, "latest", userId, userNsRoles);
                String json = objectMapper.writeValueAsString(res);
                return McpResponse.success(request.id(), new McpToolCallResult(List.of(new McpContent("text", json)), false));
            } else if ("read_skill_content".equals(name)) {
                String slug = (String) arguments.get("slug");
                String content = extractSkillMd(slug, userId, userNsRoles);
                return McpResponse.success(request.id(), new McpToolCallResult(List.of(new McpContent("text", content)), false));
            } else if ("publish_skill".equals(name)) {
                String namespace = (String) arguments.get("namespace");
                String content = (String) arguments.get("content");
                
                Object principalObj = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                if (!(principalObj instanceof PlatformPrincipal principal)) {
                    return McpResponse.success(request.id(), new McpToolCallResult(List.of(new McpContent("text", "Unauthorized to publish")), true));
                }

                List<PackageEntry> entries = List.of(new PackageEntry(
                        "SKILL.md", content.getBytes(StandardCharsets.UTF_8), content.length(), "text/markdown"
                ));
                
                SkillPublishService.PublishResult res = skillPublishService.publishFromEntries(
                        namespace, entries, principal.userId(), SkillVisibility.PUBLIC, principal.platformRoles(), false
                );
                return McpResponse.success(request.id(), new McpToolCallResult(List.of(new McpContent("text", "Published successfully. Skill ID: " + res.skillId())), false));
            }
        } catch (Exception e) {
            return McpResponse.success(request.id(), new McpToolCallResult(List.of(new McpContent("text", "Error: " + e.getMessage())), true));
        }
        
        return McpResponse.error(request.id(), -32601, "Tool not found: " + name);
    }

    private String extractSkillMd(String slug, String userId, Map<Long, NamespaceRole> userNsRoles) throws Exception {
        String[] parts = slug.split("/", 2);
        String ns = parts.length > 1 ? parts[0].replace("@", "") : "global";
        String sk = parts.length > 1 ? parts[1] : slug;
        
        SkillDownloadService.DownloadResult result = skillDownloadService.downloadLatest(
                ns, sk, userId, userNsRoles
        );
        
        try (InputStream is = result.openContent();
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().equalsIgnoreCase("SKILL.md")) {
                    return new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        return "SKILL.md not found in package";
    }
}
