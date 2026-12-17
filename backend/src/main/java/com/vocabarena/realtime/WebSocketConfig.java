package com.vocabarena.realtime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
class WebSocketConfig implements WebSocketConfigurer {

    private final RealtimeGateway gateway;
    private final String frontendOrigin;

    WebSocketConfig(RealtimeGateway gateway, @Value("${vocab-arena.frontend-origin}") String frontendOrigin) {
        this.gateway = gateway;
        this.frontendOrigin = frontendOrigin;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // The Origin check is what stops other sites from opening a socket with the player's cookie.
        registry.addHandler(gateway, "/ws").setAllowedOrigins(frontendOrigin.trim().split("\\s*,\\s*")); // comma-separated list
    }
}
