package vn.ptit.matharena.websocket;

import com.fasterxml.jackson.databind.*;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.*;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import vn.ptit.matharena.dto.*;
import vn.ptit.matharena.service.ArenaService;

@Component
public class ArenaSocketHandler extends TextWebSocketHandler {
    private static final Logger log=LoggerFactory.getLogger(ArenaSocketHandler.class);
    private final ConnectionHub hub;private final ArenaService arena;private final ObjectMapper json;
    private final ConcurrentHashMap<String,long[]> limits=new ConcurrentHashMap<>();
    public ArenaSocketHandler(ConnectionHub hub,ArenaService arena,ObjectMapper json){this.hub=hub;this.arena=arena;this.json=json;}
    @Override public void afterConnectionEstablished(WebSocketSession session){
        session.setTextMessageSizeLimit(8192);long user=(long)session.getAttributes().get("userId");
        try{arena.requireSessionVersion(user,(int)session.getAttributes().get("authVersion"));}catch(ApiException e){try{session.close(new CloseStatus(4003,"Session expired"));}catch(Exception ignored){}return;}
        hub.attach(user,session);
        arena.dispatchConnected(user);
    }
    @Override protected void handleTextMessage(WebSocketSession session,TextMessage message){
        long user=(long)session.getAttributes().get("userId");
        if(!hub.owns(user,session.getId()))return;
        long[] rate=limits.computeIfAbsent(session.getId(),s->new long[]{System.nanoTime(),0});
        synchronized(rate){if(System.nanoTime()-rate[0]>10_000_000_000L){rate[0]=System.nanoTime();rate[1]=0;}if(++rate[1]>50){if(rate[1]==51)log.warn("WebSocket rate limit user={}",user);hub.send(user,"ERROR",Views.map("message","Bạn thao tác quá nhanh. Hãy chờ vài giây."));return;}}
        try{
            JsonNode event=json.readTree(message.getPayload());String type=event.path("type").asText();
            if("PING".equals(type)){hub.send(user,"PONG",Views.map("clientTime",event.path("clientTime").asLong()));return;}
            arena.dispatch(user,type,event,session.getId(),(int)session.getAttributes().get("authVersion"));
        }catch(ApiException e){hub.send(user,"ERROR",Views.map("message",e.getMessage()));}
        catch(Exception e){log.warn("Rejected or failed WebSocket event user={}: {}",user,e.getClass().getSimpleName());hub.send(user,"ERROR",Views.map("message","Không xử lý được thao tác. Vui lòng thử lại."));}
    }
    @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status){
        limits.remove(session.getId());long user=(long)session.getAttributes().get("userId");if(hub.detach(user,session.getId()))arena.dispatchDisconnected(user);
    }
}
