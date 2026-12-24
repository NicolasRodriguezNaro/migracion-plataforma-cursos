package proyectasaber.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;
import proyectasaber.websocket.OralLiveHandler;

/**
 * Registra el WebSocket de la evaluacion oral en /api/sesion-oral/live
 * (mismo path que el @ServerEndpoint original).
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final OralLiveHandler oralLiveHandler;

    public WebSocketConfig(OralLiveHandler oralLiveHandler) {
        this.oralLiveHandler = oralLiveHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(oralLiveHandler, "/api/sesion-oral/live");
    }

    /** Limites de buffer equivalentes a setMaxTextMessageBufferSize(1 MB) del socket original. */
    @Bean
    public ServletServerContainerFactoryBean createWebSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(1024 * 1024);
        container.setMaxBinaryMessageBufferSize(1024 * 1024);
        return container;
    }
}
