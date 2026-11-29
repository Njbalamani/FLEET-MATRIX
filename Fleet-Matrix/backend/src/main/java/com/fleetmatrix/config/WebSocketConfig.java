package com.fleetmatrix.config;

import com.fleetmatrix.auth.security.AuthenticatedPrincipal;
import com.fleetmatrix.auth.security.JwtService;
import com.fleetmatrix.common.TenantContext;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService jwtService;

    public WebSocketConfig(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*").withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }
                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String token = firstHeader(accessor, "token", "Authorization");
                    if (token != null) {
                        JwtService.TokenClaims claims = jwtService.parse(
                                token.startsWith("Bearer ") ? token.substring(7) : token);
                        AuthenticatedPrincipal principal = new AuthenticatedPrincipal(
                                claims.tenantId(), claims.subject(), claims.roles());
                        List<SimpleGrantedAuthority> authorities = claims.roles().stream()
                                .map(SimpleGrantedAuthority::new)
                                .toList();
                        accessor.setUser(new UsernamePasswordAuthenticationToken(principal, token, authorities));
                        Map<String, Object> attributes = accessor.getSessionAttributes();
                        if (attributes != null) {
                            attributes.put("tenantId", claims.tenantId());
                        }
                    }
                }
                Map<String, Object> attributes = accessor.getSessionAttributes();
                if (attributes != null && attributes.get("tenantId") instanceof java.util.UUID tenantId) {
                    TenantContext.set(tenantId);
                }
                return message;
            }

            @Override
            public void afterSendCompletion(Message<?> message, MessageChannel channel, boolean sent, Exception ex) {
                TenantContext.clear();
                SecurityContextHolder.clearContext();
            }
        });
    }

    private String firstHeader(StompHeaderAccessor accessor, String... names) {
        for (String name : names) {
            List<String> values = accessor.getNativeHeader(name);
            if (values != null && !values.isEmpty()) {
                return values.get(0);
            }
        }
        return null;
    }
}
