package vn.ptit.matharena.websocket;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.*;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
import vn.ptit.matharena.repository.UserRepository;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final ArenaSocketHandler handler;
    private final ConnectionHub hub;
    private final String[] origins;
    private final UserRepository users;

    public WebSocketConfig(ArenaSocketHandler handler, ConnectionHub hub, UserRepository users,
            @Value("${arena.allowed-origins}") String origins) {
        this.handler = handler;
        this.hub = hub;
        this.users = users;
        this.origins = origins.split(",");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws").setAllowedOrigins(origins).addInterceptors(new HandshakeInterceptor() {
            public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                    WebSocketHandler handler, Map<String, Object> attributes) {
                String ticket = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams()
                        .getFirst("ticket");
                var grant = hub.consumeTicket(ticket);
                var user = grant == null ? null : users.findById(grant.userId()).orElse(null);
                if (user == null || !"HOAT_DONG".equals(user.status) || user.authVersion != grant.authVersion()) {
                    response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
                    return false;
                }
                attributes.put("userId", user.id);
                attributes.put("authVersion", user.authVersion);
                return true;
            }

            public void afterHandshake(ServerHttpRequest req, ServerHttpResponse res, WebSocketHandler handler,
                    Exception ex) {
            }
        });
    }
}
