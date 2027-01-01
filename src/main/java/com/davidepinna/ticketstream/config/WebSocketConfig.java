package com.davidepinna.ticketstream.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Por aquí el servidor enviará los avisos a los clientes (ej. "/topic/seats")
        config.enableSimpleBroker("/topic");
        // Prefijo para que los clientes envíen mensajes al servidor
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Este es el punto de conexión inicial desde el Frontend (Angular/React)
        registry.addEndpoint("/ws-cinema").setAllowedOriginPatterns("*").withSockJS();
    }
}
