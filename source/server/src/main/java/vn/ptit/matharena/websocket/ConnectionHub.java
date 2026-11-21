package vn.ptit.matharena.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import vn.ptit.matharena.dto.Views;

/** One controlling session per account; single-use tickets never contain the long-lived JWT. */
@Component
public class ConnectionHub {
    public record Grant(long userId,int authVersion){}
    private record Ticket(Grant grant,Instant expires){}
    private final Map<String,Ticket> tickets=new ConcurrentHashMap<>();
    private final Map<Long,WebSocketSession> sessions=new ConcurrentHashMap<>();
    private final ObjectMapper json;private final AtomicLong version=new AtomicLong();
    public ConnectionHub(ObjectMapper json){this.json=json;}
    public String issueTicket(long userId,int authVersion){
        tickets.entrySet().removeIf(e->e.getValue().expires.isBefore(Instant.now()));
        String value=UUID.randomUUID().toString()+UUID.randomUUID();tickets.put(value,new Ticket(new Grant(userId,authVersion),Instant.now().plusSeconds(30)));return value;
    }
    public Grant consumeTicket(String value){if(value==null)return null;Ticket t=tickets.remove(value);return t!=null&&t.expires.isAfter(Instant.now())?t.grant:null;}
    public void attach(long user,WebSocketSession raw){
        WebSocketSession wrapped=new ConcurrentWebSocketSessionDecorator(raw,2000,64*1024);
        WebSocketSession old=sessions.put(user,wrapped);
        if(old!=null){try{old.sendMessage(new TextMessage(json.writeValueAsString(Views.map("type","SESSION_REPLACED","data",Views.map("message","Trận đấu đã được mở ở tab khác.")))));old.close(new CloseStatus(4001,"Session replaced"));}catch(Exception ignored){}}
    }
    public boolean owns(long user,String sessionId){WebSocketSession s=sessions.get(user);return s!=null&&s.isOpen()&&s.getId().equals(sessionId);}
    public boolean detach(long user,String sessionId){WebSocketSession s=sessions.get(user);return s!=null&&s.getId().equals(sessionId)&&sessions.remove(user,s);}
    public boolean online(long user){WebSocketSession s=sessions.get(user);return s!=null&&s.isOpen();}
    public void close(long user){WebSocketSession s=sessions.get(user);if(s!=null)try{s.close(new CloseStatus(4003,"Account unavailable"));}catch(Exception ignored){}}
    public void send(long user,String type,Object data){
        WebSocketSession s=sessions.get(user);if(s==null||!s.isOpen())return;
        try{s.sendMessage(new TextMessage(json.writeValueAsString(Views.map("type",type,"data",data,"version",version.incrementAndGet(),"serverTime",System.currentTimeMillis()))));}
        catch(Exception ignored){try{s.close(CloseStatus.SESSION_NOT_RELIABLE);}catch(Exception ignoredAgain){}}
    }
}
