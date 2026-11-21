package vn.ptit.matharena.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.LongConsumer;
import jakarta.annotation.PreDestroy;
import org.slf4j.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import vn.ptit.matharena.dto.*;
import vn.ptit.matharena.entity.*;
import vn.ptit.matharena.game.*;
import vn.ptit.matharena.websocket.ConnectionHub;

/**
 * Single-server coordinator. One monitor serializes competing commands, scheduler callbacks,
 * reconnect and match creation. Each match keeps independent state and deadlines; no thread
 * sleeps for a round. PersistenceService owns database transactions and finalization guards.
 */
@Service
public class ArenaService {
    private static final Logger log=LoggerFactory.getLogger(ArenaService.class);
    private final PersistenceService store;private final ConnectionHub hub;private final ClockSource clock;
    private final Map<Long,Game> games=new LinkedHashMap<>();private final Map<Long,Long> active=new HashMap<>();
    private final Map<Long,Long> lastResult=new HashMap<>();private final LinkedHashMap<Long,Search> queue=new LinkedHashMap<>();
    private final Object arrivalLock=new Object();
    private final ThreadPoolExecutor events=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(2048),task->{Thread thread=new Thread(task,"arena-events");thread.setDaemon(true);return thread;});
    private long nextTournamentTick;
    public ArenaService(PersistenceService store,ConnectionHub hub,ClockSource clock){this.store=store;this.hub=hub;this.clock=clock;}
    private record Search(long userId,int rating,long since,String mode,String type){}
    static final class Round {
        MatchQuestion question;long attemptId,openedNs,deadlineNs;Instant deadline;String option;Long elapsedNs;boolean correct;
        boolean answered(){return option!=null;}
    }
    static final class Player {
        long id;Map<String,Object> profile;int score,correctCount,index;long correctTimeNs;Long disconnectedNs;long penaltyUntilNs;Instant penaltyDeadline;Round round;
    }
    static final class Game {
        long id;String mode,type,phase="QUESTION",reason;Long roomId,bracketId,winner;Player[] players;
        List<MatchQuestion> questions;int index;long endNs,revealUntilNs;Instant endAt,revealAt;
        boolean endAfterReveal,playComplete,finished;Map<String,Object> reveal;
    }
    /** Capture acceptance time and enqueue together so timeout cannot overtake an accepted message. */
    private void enqueue(long user,LongConsumer action){
        synchronized(arrivalLock){long receivedNs=clock.nanoTime();
            try{events.execute(()->{try{action.accept(receivedNs);}catch(ApiException e){hub.send(user,"ERROR",Views.map("message",e.getMessage()));}catch(Exception e){log.error("Queued arena event failed user={}",user,e);hub.send(user,"ERROR",Views.map("message","Server chưa xử lý được thao tác. Vui lòng thử lại."));}});}
            catch(RejectedExecutionException e){hub.send(user,"ERROR",Views.map("message","Server đang bận. Vui lòng thử lại sau ít giây."));}
        }
    }
    public void dispatch(long user,String type,JsonNode payload,String sessionId,int authVersion){enqueue(user,received->{requireSessionVersion(user,authVersion);command(user,type,payload,received,sessionId);});}
    public synchronized void requireSessionVersion(long user,int authVersion){var account=store.user(user);if(!"HOAT_DONG".equals(account.status)||account.authVersion!=authVersion)throw new ApiException(401,"Phiên đăng nhập đã hết hiệu lực. Vui lòng đăng nhập lại.");}
    public void dispatchConnected(long user){enqueue(user,received->connectedAt(user,received));}
    public void dispatchDisconnected(long user){enqueue(user,received->disconnectedAt(user,received));}
    @PreDestroy void shutdown(){events.shutdownNow();}
    private synchronized void connectedAt(long user,long receivedNs){
        store.requireActive(user);Game g=gameFor(user);
        if(g!=null){Player p=player(g,user);if(p.disconnectedNs!=null&&receivedNs-p.disconnectedNs>=Rules.RECONNECT_NS){sendState(user);throw ApiException.bad("Bạn đã hết thời hạn kết nối lại của trận này.");}p.disconnectedNs=null;store.connection(g.id,user,null);checkDisconnect(g,receivedNs);broadcast(g);}
        sendState(user);Room r=store.roomFor(user);if(r!=null)broadcastRoom(r);
    }
    private synchronized void disconnectedAt(long user,long receivedNs){
        queue.remove(user);Game g=gameFor(user);if(g!=null){Player p=player(g,user);if(p.disconnectedNs==null){p.disconnectedNs=receivedNs;store.connection(g.id,user,clock.instant());}broadcast(g);}
    }
    public synchronized Map<String,Object> state(long user){
        var state=store.profile(user);
        if("ADMIN".equals(store.user(user).role)){state.put("room",null);state.put("queue",null);state.put("game",null);state.put("result",null);state.put("serverTime",clock.instant().toEpochMilli());return state;}
        Room room=store.roomFor(user);state.put("room",room==null?null:store.roomView(room));
        Search search=queue.get(user);state.put("queue",search==null?null:Views.map("since",clock.instant().minusNanos(Math.max(0,clock.nanoTime()-search.since)).toEpochMilli(),"rating",search.rating,"mode",search.mode,"type",search.type));
        Game g=gameFor(user);state.put("game",g==null?null:gameView(g,user));
        Long result=lastResult.get(user);state.put("result",g==null&&result!=null?store.matchDetail(result,user):null);state.put("serverTime",clock.instant().toEpochMilli());return state;
    }
    private void sendState(long user){if(hub.online(user))hub.send(user,"STATE",state(user));}
    private void broadcast(Game g){for(Player p:g.players)sendState(p.id);}
    private void broadcastRoom(Room r){for(RoomMember member:store.roomMembers(r.id))sendState(member.userId);}
    private Game gameFor(long user){Long id=active.get(user);return id==null?null:games.get(id);}
    private Player player(Game g,long id){return g.players[0].id==id?g.players[0]:g.players[1];}
    private void requireFree(long user){store.requirePlayer(user);if(active.containsKey(user)||queue.containsKey(user))throw ApiException.bad("Bạn đang thi đấu hoặc tìm trận.");}
    public synchronized Map<String,Object> createRoom(long user,String mode){
        requireFree(user);if(!List.of("CLASSIC","SPEED").contains(mode))throw ApiException.bad("Chế độ không hợp lệ.");Room r=store.createRoom(user,mode,clock.instant());lastResult.remove(user);sendState(user);return store.roomView(r);
    }
    public synchronized Map<String,Object> joinRoom(long user,String code){requireFree(user);Room r=store.joinRoom(user,code,clock.instant());lastResult.remove(user);broadcastRoom(r);return store.roomView(r);}
    public synchronized void leaveRoom(long user){
        if(active.containsKey(user))throw ApiException.bad("Không thể rời phòng khi đang thi đấu. Dùng bỏ cuộc nếu muốn kết thúc.");
        Room r=store.roomFor(user);store.leaveRoom(user);sendState(user);if(r!=null)broadcastRoom(r);
    }
    private synchronized void command(long user,String type,JsonNode payload,long receivedNs){
        store.requireActive(user);
        if(!Set.of("GET_STATE","CLEAR_RESULT").contains(type))store.requirePlayer(user);
        switch(type){
            case "GET_STATE" -> sendState(user);
            case "SAN_SANG" -> {Room r=store.ready(user,payload.path("ready").asBoolean());broadcastRoom(r);}
            case "BAT_DAU_TRAN" -> startRoom(user);
            case "GUI_DAP_AN" -> answer(user,payload.path("matchId").asLong(),payload.path("matchQuestionId").asLong(),payload.path("optionId").asText(),receivedNs);
            case "TIM_TRAN" -> searchMatch(user,payload.path("mode").asText("CLASSIC"));
            case "TIM_TRAN_NGAU_NHIEN" -> searchMatch(user,payload.path("mode").asText());
            case "HUY_TIM_TRAN" -> {queue.remove(user);sendState(user);}
            case "BO_CUOC" -> {
                Game g=gameFor(user);if(g==null)throw ApiException.bad("Bạn không ở trong trận.");
                if(player(g,user).disconnectedNs!=null)throw ApiException.bad("Bạn chưa có quyền tiếp tục trận hoặc đã hết hạn kết nối lại.");
                if(checkDisconnect(g,receivedNs))throw ApiException.bad("Trận đã được xác định kết quả.");
                if(g.playComplete||g.endAfterReveal)throw ApiException.bad("Phần thi đã kết thúc. Vui lòng chờ kết quả.");
                finish(g,"KET_THUC",g.players[0].id==user?g.players[1].id:g.players[0].id,"BO_CUOC");
            }
            case "CLEAR_RESULT" -> {lastResult.remove(user);sendState(user);}
            default -> throw ApiException.bad("Loại thông điệp không được hỗ trợ.");
        }
    }
    private synchronized void command(long user,String type,JsonNode payload,long receivedNs,String sessionId){
        if(!hub.owns(user,sessionId))throw new ApiException(403,"Tab này đã mất quyền điều khiển trận.");
        command(user,type,payload,receivedNs);
    }
    private void startRoom(long user){
        Room r=store.roomFor(user);if(r==null||r.ownerId!=user)throw new ApiException(403,"Chỉ chủ phòng được bắt đầu trận.");
        if(!"CHO".equals(r.status))throw ApiException.bad("Phòng không ở trạng thái chờ.");
        var members=store.roomMembers(r.id);if(members.size()!=2||members.stream().anyMatch(p->!p.ready||!hub.online(p.userId)))throw ApiException.bad("Cần hai người đang kết nối và đã sẵn sàng.");
        start(r.mode,"THUONG",r.id,null,members.get(0).userId,members.get(1).userId);
    }
    private void start(String mode,String type,Long room,Long bracket,long a,long b){
        requireFree(a);requireFree(b);if(a==b)throw ApiException.bad("Cần hai tài khoản khác nhau.");
        var created=store.createMatch(mode,type,room,bracket,a,b,clock.instant());Game g=new Game();g.id=created.match().id;g.mode=mode;g.type=type;g.roomId=room;g.bracketId=bracket;g.questions=new ArrayList<>(created.questions());g.players=new Player[]{new Player(),new Player()};
        for(int i=0;i<2;i++){Player p=g.players[i];p.id=i==0?a:b;p.profile=Views.user(store.user(p.id));active.put(p.id,g.id);lastResult.remove(p.id);}
        games.put(g.id,g);g.endNs=clock.nanoTime()+Rules.SPEED_NS;g.endAt=clock.instant().plusSeconds(120);
        if("CLASSIC".equals(mode))openClassic(g);else for(Player p:g.players)openSpeed(g,p);
        broadcast(g);
    }
    private Round issue(Game g,Player p,MatchQuestion q,long opened,long duration,Instant deadline){
        Round r=new Round();r.question=q;r.openedNs=opened;r.deadlineNs=opened+duration;r.deadline=deadline;r.attemptId=store.issue(q.id,p.id,clock.instant(),deadline).id;return r;
    }
    private void openClassic(Game g){
        g.phase="QUESTION";g.reveal=null;long now=clock.nanoTime();Instant deadline=clock.instant().plusSeconds(20);MatchQuestion q=g.questions.get(g.index);
        for(Player p:g.players)p.round=issue(g,p,q,now,Rules.CLASSIC_NS,deadline);
    }
    private void openSpeed(Game g,Player p){
        long now=clock.nanoTime();if(now>=g.endNs)return;
        if(p.index>=g.questions.size())g.questions.add(store.appendQuestion(g.id,g.questions.size()+1));
        long duration=Math.min(Rules.QUESTION_NS,g.endNs-now);Instant deadline=clock.instant().plusNanos(duration);p.round=issue(g,p,g.questions.get(p.index),now,duration,deadline);p.penaltyUntilNs=0;p.penaltyDeadline=null;
    }
    private void answer(long user,long match,long question,String option,long receivedNs){
        Game g=gameFor(user);if(g==null||g.id!=match)throw ApiException.bad("Bạn không thuộc trận đang gửi đáp án.");
        Player p=player(g,user);Round r=p.round;
        if(p.disconnectedNs!=null)throw ApiException.bad("Kết nối này chưa có quyền tiếp tục trận.");
        if(g.playComplete||g.finished||!"QUESTION".equals(g.phase)||r==null)throw ApiException.bad("Hiện chưa có câu hỏi để trả lời.");
        if(r.question.id!=question)throw ApiException.bad("Câu hỏi chưa được phát hoặc không còn là câu hiện tại.");
        if(r.answered())throw ApiException.bad("Bạn đã gửi đáp án cho câu này.");
        if(!option.matches("[ABCD]"))throw ApiException.bad("Đáp án phải là A, B, C hoặc D.");
        if(receivedNs<r.openedNs||receivedNs>=r.deadlineNs||("SPEED".equals(g.mode)&&receivedNs>=g.endNs))throw ApiException.bad("Đáp án đã quá thời hạn.");
        long elapsed=receivedNs-r.openedNs;
        if(!store.accept(r.attemptId,option,elapsed,clock.instant()))throw ApiException.bad("Đáp án đã được tiếp nhận trước đó.");
        r.option=option;r.elapsedNs=elapsed;r.correct=option.equals(r.question.correctOption);
        if("CLASSIC".equals(g.mode)){
            hub.send(user,"DAP_AN_DA_NHAN",Views.map("matchId",g.id,"matchQuestionId",question));
            if(g.players[0].round.answered()&&g.players[1].round.answered())resolveClassic(g);
        }else{
            applyScore(p,r,r.correct?10:-5,false);p.index++;p.round=null;
            hub.send(user,"DAP_AN_DA_NHAN",Views.map("matchId",g.id,"correct",r.correct,"points",r.correct?10:-5));
            if(r.correct)openSpeed(g,p);else{p.penaltyUntilNs=clock.nanoTime()+Rules.PENALTY_NS;p.penaltyDeadline=clock.instant().plusSeconds(3);}
        }
        broadcast(g);
    }
    private void applyScore(Player p,Round r,int points,boolean expired){
        store.score(r.attemptId,r.correct,points,expired);p.score+=points;if(r.correct){p.correctCount++;p.correctTimeNs+=r.elapsedNs;}
    }
    private void resolveClassic(Game g){
        Player a=g.players[0],b=g.players[1];Round ra=a.round,rb=b.round;
        int[] points=Rules.classic(ra.correct,rb.correct,ra.elapsedNs==null?Long.MAX_VALUE:ra.elapsedNs,rb.elapsedNs==null?Long.MAX_VALUE:rb.elapsedNs);
        applyScore(a,ra,points[0],!ra.answered());applyScore(b,rb,points[1],!rb.answered());
        g.phase="RESULT";g.revealUntilNs=clock.nanoTime()+Rules.REVEAL_NS;g.revealAt=clock.instant().plusNanos(Rules.REVEAL_NS);
        g.reveal=Views.map("correctOption",ra.question.correctOption,"explanation",ra.question.explanation,"points",List.of(points[0],points[1]),"options",List.of(ra.option==null?"—":ra.option,rb.option==null?"—":rb.option));
        if(g.index<9)return;
        if(g.index==9){
            if(a.score!=b.score){g.winner=a.score>b.score?a.id:b.id;g.endAfterReveal=true;g.reason="HET_CAU";}
            else if(!"GIAI_DAU".equals(g.type)){g.winner=null;g.endAfterReveal=true;g.reason="HET_CAU";}
        }else{
            if(ra.correct!=rb.correct)g.winner=ra.correct?a.id:b.id;
            else if(ra.correct&&Math.abs(ra.elapsedNs-rb.elapsedNs)>Rules.SPEED_TIE_NS)g.winner=ra.elapsedNs<rb.elapsedNs?a.id:b.id;
            if(g.winner!=null){g.endAfterReveal=true;g.reason="HET_CAU";}
            else if(g.index==14){
                if(a.correctCount!=b.correctCount)g.winner=a.correctCount>b.correctCount?a.id:b.id;
                else if(a.correctTimeNs!=b.correctTimeNs)g.winner=a.correctTimeNs<b.correctTimeNs?a.id:b.id;
                g.endAfterReveal=true;g.reason=g.winner==null?"HOA_DAU_LAI":"HET_CAU";
            }
        }
    }
    private void naturalEnd(Game g){
        g.playComplete=true;g.phase="WAIT_RECONNECT";
        if("SPEED".equals(g.mode)){
            Player a=g.players[0],b=g.players[1];g.reason="HET_GIO";
            if(a.score!=b.score)g.winner=a.score>b.score?a.id:b.id;
            else if(a.correctTimeNs!=b.correctTimeNs)g.winner=a.correctTimeNs<b.correctTimeNs?a.id:b.id;
            else g.winner=null;
        }
        if(Arrays.stream(g.players).allMatch(p->p.disconnectedNs==null))finish(g,"KET_THUC",g.winner,g.reason);
    }
    private boolean checkDisconnect(Game g,long now){
        Player a=g.players[0],b=g.players[1];boolean ax=a.disconnectedNs!=null&&now-a.disconnectedNs>=Rules.RECONNECT_NS,bx=b.disconnectedNs!=null&&now-b.disconnectedNs>=Rules.RECONNECT_NS;
        if(ax&&bx){finish(g,"HUY",null,"CA_HAI_MAT_MANG");return true;}
        if(ax&&b.disconnectedNs==null){finish(g,"KET_THUC",b.id,"BO_CUOC");return true;}
        if(bx&&a.disconnectedNs==null){finish(g,"KET_THUC",a.id,"BO_CUOC");return true;}
        if(g.playComplete&&a.disconnectedNs==null&&b.disconnectedNs==null){finish(g,"KET_THUC",g.winner,g.reason);return true;}return false;
    }
    private void finish(Game g,String status,Long winner,String reason){
        if(g.finished)return;
        store.finish(g.id,status,winner,reason,clock.instant());g.finished=true;g.winner=winner;g.reason=reason;
        for(Player p:g.players){active.remove(p.id);lastResult.put(p.id,g.id);}games.remove(g.id);broadcast(g);
        if(g.roomId!=null)broadcastRoom(store.room(g.roomId));
    }
    private Map<String,Object> gameView(Game g,long viewer){
        Player self=player(g,viewer);Map<String,Object> question=null;
        if(self.round!=null&&!g.playComplete){question=Views.question(self.round.question);question.put("deadline",self.round.deadline.toEpochMilli());question.put("submitted",self.round.option);}
        return Views.map("id",g.id,"mode",g.mode,"type",g.type,"phase",g.phase,"question",question,"round",g.index+1,"reveal",g.reveal,"nextRoundAt",g.revealAt==null?null:g.revealAt.toEpochMilli(),"deadline","SPEED".equals(g.mode)?g.endAt.toEpochMilli():null,"penaltyUntil",self.penaltyDeadline==null?null:self.penaltyDeadline.toEpochMilli(),"players",Arrays.stream(g.players).map(p->Views.map("user",p.profile,"score",p.score,"correct",p.correctCount,"progress",p.index,"submitted",p.round!=null&&p.round.answered(),"online",p.disconnectedNs==null,"reconnectDeadline",p.disconnectedNs==null?null:clock.instant().plusNanos(Math.max(0,Rules.RECONNECT_NS-(clock.nanoTime()-p.disconnectedNs))).toEpochMilli())).toList());
    }
    private void searchMatch(long user,String mode){
        requireFree(user);
        if(!Set.of("CLASSIC","SPEED").contains(mode))throw ApiException.bad("Chế độ không hợp lệ.");
        if(store.roomFor(user)!=null)throw ApiException.bad("Hãy rời phòng trước khi tìm trận.");
        queue.put(user,new Search(user,store.user(user).rating,clock.nanoTime(),mode,"XEP_HANG"));
        lastResult.remove(user);sendState(user);matchQueue();
    }
    private void matchQueue(){
        queue.values().removeIf(search->!hub.online(search.userId));
        boolean matched;
        do{matched=false;List<Search> searches=new ArrayList<>(queue.values());long now=clock.nanoTime();
            for(Search a:searches){
                List<Search> candidates=new ArrayList<>(searches.stream().filter(b->b.userId!=a.userId&&hub.online(b.userId)&&a.mode.equals(b.mode)&&a.type.equals(b.type)).toList());
                Search best=candidates.stream().filter(b->Math.abs(a.rating-b.rating)<=Math.min(Rules.searchRange(now-a.since),Rules.searchRange(now-b.since))).min(Comparator.<Search>comparingInt(b->Math.abs(a.rating-b.rating)).thenComparingLong(Search::since)).orElse(null);
                if(best!=null&&hub.online(a.userId)){
                    queue.remove(a.userId);queue.remove(best.userId);
                    try{start(a.mode,a.type,null,null,a.userId,best.userId);}catch(ApiException e){hub.send(a.userId,"ERROR",Views.map("message",e.getMessage()));hub.send(best.userId,"ERROR",Views.map("message",e.getMessage()));sendState(a.userId);sendState(best.userId);}
                    matched=true;break;
                }
            }
        }while(matched);
    }
    public synchronized Map<String,Object> createTournament(long user,String name,int capacity){store.requirePlayer(user);Tournament t=store.createTournament(user,name,capacity,clock.instant());return store.tournamentView(t.id);}
    public synchronized Map<String,Object> joinTournament(long user,String code){store.requirePlayer(user);Tournament t=store.joinTournament(user,code,clock.instant());notifyTournament(t.id);return store.tournamentView(t.id);}
    public synchronized void cancelTournament(long user,long id){store.requirePlayer(user);for(long recipient:store.cancelTournament(id,user))hub.send(recipient,"TOURNAMENT_UPDATED",Views.map("id",id));}
    public synchronized void leaveTournament(long user,long id){store.requirePlayer(user);store.leaveTournament(id,user);notifyTournament(id);hub.send(user,"TOURNAMENT_UPDATED",Views.map("id",id));}
    public synchronized void startTournament(long user,long id){
        store.requirePlayer(user);
        for(TournamentMember member:store.tournamentMembers(id)){requireFree(member.userId);if(!hub.online(member.userId)||store.roomFor(member.userId)!=null)throw ApiException.bad("Tất cả thành viên cần trực tuyến và đã rời phòng riêng.");}
        store.startTournament(id,user,clock.instant());notifyTournament(id);nextTournamentTick=0;
    }
    private void notifyTournament(long id){for(TournamentMember member:store.tournamentMembers(id))hub.send(member.userId,"TOURNAMENT_UPDATED",Views.map("id",id));}
    @Scheduled(fixedDelay=100) public void scheduledTick(){enqueue(0,this::tickAt);}
    private synchronized void tickAt(long now){
        for(Game g:new ArrayList<>(games.values())){
            try{
                if(checkDisconnect(g,now))continue;boolean changed=false;
                if(!g.playComplete){
                    if("CLASSIC".equals(g.mode)){
                        if("QUESTION".equals(g.phase)&&now>=g.players[0].round.deadlineNs){resolveClassic(g);changed=true;}
                        else if("RESULT".equals(g.phase)&&now>=g.revealUntilNs){if(g.endAfterReveal)naturalEnd(g);else{g.index++;openClassic(g);}changed=true;}
                    }else if(now>=g.endNs){
                        for(Player p:g.players)if(p.round!=null&&!p.round.answered()){applyScore(p,p.round,0,true);p.round=null;}
                        naturalEnd(g);changed=true;
                    }else for(Player p:g.players){
                        if(p.round!=null&&!p.round.answered()&&now>=p.round.deadlineNs){applyScore(p,p.round,0,true);p.index++;p.round=null;openSpeed(g,p);changed=true;}
                        else if(p.round==null&&p.penaltyUntilNs>0&&now>=p.penaltyUntilNs){openSpeed(g,p);changed=true;}
                    }
                }
                if(changed&&!g.finished)broadcast(g);
            }catch(Exception e){log.error("Match event failed match={}",g.id,e);try{finish(g,"GIAN_DOAN",null,"LOI_HE_THONG");}catch(Exception nested){log.error("Cannot persist interrupted match={}",g.id,nested);}}
        }
        matchQueue();
        if(now>=nextTournamentTick){nextTournamentTick=now+Rules.SECOND;
            for(Bracket b:store.readyBrackets())if(!active.containsKey(b.playerOne)&&!active.containsKey(b.playerTwo)&&!queue.containsKey(b.playerOne)&&!queue.containsKey(b.playerTwo)&&hub.online(b.playerOne)&&hub.online(b.playerTwo)&&store.roomFor(b.playerOne)==null&&store.roomFor(b.playerTwo)==null){
                try{start("CLASSIC","GIAI_DAU",null,b.id,b.playerOne,b.playerTwo);notifyTournament(b.tournamentId);}catch(ApiException e){hub.send(b.playerOne,"ERROR",Views.map("message",e.getMessage()));hub.send(b.playerTwo,"ERROR",Views.map("message",e.getMessage()));}
            }
        }
    }
}
