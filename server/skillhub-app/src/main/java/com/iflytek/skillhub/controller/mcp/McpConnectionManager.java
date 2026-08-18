package com.iflytek.skillhub.controller.mcp;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.concurrent.ConcurrentHashMap;
import java.io.IOException;

@Component
public class McpConnectionManager {
    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public void add(String id, SseEmitter emitter) {
        emitters.put(id, emitter);
        emitter.onCompletion(() -> emitters.remove(id));
        emitter.onTimeout(() -> {
            emitter.complete();
            emitters.remove(id);
        });
        emitter.onError(e -> emitters.remove(id));
    }

    public void send(String id, Object data) {
        SseEmitter emitter = emitters.get(id);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event().name("message").data(data));
            } catch (IOException e) {
                emitter.completeWithError(e);
                emitters.remove(id);
            }
        }
    }
}
