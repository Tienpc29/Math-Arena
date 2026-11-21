package vn.ptit.matharena.service;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.ptit.matharena.dto.*;
import vn.ptit.matharena.entity.*;
import vn.ptit.matharena.game.Rules;
import vn.ptit.matharena.game.MathExpression;

/** Transaction boundaries for rooms, immutable question snapshots, scoring and brackets. */
@Service
@Transactional
public class PersistenceService {
    @PersistenceContext private EntityManager em;
    public User user(long id){User u=em.find(User.class,id);if(u==null)throw ApiException.missing();return u;}
    public void requireActive(long id){if(!"HOAT_DONG".equals(user(id).status))throw new ApiException(403,"Tài khoản đã bị khóa.");}
    public void requirePlayer(long id){requireActive(id);if(!"USER".equals(user(id).role))throw new ApiException(403,"Tài khoản quản trị không tham gia thi đấu.");}
    private <T> T persist(T value){em.persist(value);return value;}
    private String code(){return UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);}
    private <T> List<T> list(String jpql,Class<T> type,Object...params){
        TypedQuery<T> q=em.createQuery(jpql,type);for(int i=0;i<params.length;i+=2)q.setParameter((String)params[i],params[i+1]);return q.getResultList();
    }
    public Room roomFor(long userId){
        var rows=list("select r from Room r, RoomMember m where m.roomId=r.id and m.userId=:u and r.status<>'DONG'",Room.class,"u",userId);return rows.isEmpty()?null:rows.get(0);
    }
    public Room room(long id){Room r=em.find(Room.class,id);if(r==null)throw ApiException.missing();return r;}
    public Room createRoom(long owner,String mode,Instant now){
        if(roomFor(owner)!=null)throw ApiException.bad("Bạn đang ở một phòng. Hãy rời phòng trước.");
        Room r=new Room();r.code=code();r.ownerId=owner;r.mode=mode;r.status="CHO";r.createdAt=now;persist(r);
        RoomMember m=new RoomMember();m.roomId=r.id;m.userId=owner;m.joinedAt=now;persist(m);return r;
    }
    public Room joinRoom(long player,String code,Instant now){
        Room existing=roomFor(player);if(existing!=null)throw ApiException.bad("Bạn đang ở một phòng. Hãy rời phòng trước.");
        var rows=list("select r from Room r where r.code=:c and r.status='CHO'",Room.class,"c",code.trim().toUpperCase(Locale.ROOT));
        if(rows.isEmpty())throw ApiException.bad("Mã phòng không tồn tại hoặc trận đã bắt đầu.");
        Room r=rows.get(0);em.lock(r,LockModeType.PESSIMISTIC_WRITE);
        if(roomMembers(r.id).size()>=2)throw ApiException.bad("Phòng đã đủ hai người.");
        RoomMember m=new RoomMember();m.roomId=r.id;m.userId=player;m.joinedAt=now;persist(m);return r;
    }
    public List<RoomMember> roomMembers(long room){return list("select m from RoomMember m where m.roomId=:r order by m.joinedAt,m.id",RoomMember.class,"r",room);}
    public Room ready(long player,boolean ready){
        Room r=roomFor(player);if(r==null||!"CHO".equals(r.status))throw ApiException.bad("Bạn chưa ở phòng chờ.");
        roomMembers(r.id).stream().filter(m->m.userId==player).findFirst().orElseThrow(ApiException::missing).ready=ready;return r;
    }
    public void leaveRoom(long player){
        Room r=roomFor(player);if(r==null)return;if(!"CHO".equals(r.status))throw ApiException.bad("Hãy kết thúc trận trước khi rời phòng.");
        roomMembers(r.id).stream().filter(m->m.userId==player).forEach(em::remove);em.flush();var remaining=roomMembers(r.id);
        if(remaining.isEmpty())r.status="DONG";else if(r.ownerId==player)r.ownerId=remaining.get(0).userId;
    }
    public Map<String,Object> roomView(Room r){
        return Views.map("id",r.id,"code",r.code,"ownerId",r.ownerId,"mode",r.mode,"status",r.status,
                "players",roomMembers(r.id).stream().map(m->Views.map("user",Views.user(user(m.userId)),"ready",m.ready)).toList());
    }
    public record CreatedMatch(Match match,List<MatchQuestion> questions){}
    public CreatedMatch createMatch(String mode,String type,Long roomId,Long bracketId,long a,long b,Instant now){
        List<Question> bank=list("select q from Question q where q.status='DANG_DUNG'",Question.class);
        int needed="SPEED".equals(mode)?Math.min(600,bank.size()):"GIAI_DAU".equals(type)?15:10;
        if(bank.size()<Math.max(needed,10))throw ApiException.bad("Ngân hàng cần tối thiểu 10 câu Classic hoặc 15 câu cho giải đấu.");
        Collections.shuffle(bank);
        Match m=new Match();m.roomId=roomId;m.bracketId=bracketId;m.attemptNumber=1;m.mode=mode;m.type=type;m.status="DANG_DAU";m.rules=Rules.snapshot();m.createdAt=now;m.startedAt=now;m.deadline="SPEED".equals(mode)?now.plusSeconds(120):null;
        if(bracketId!=null){
            m.attemptNumber=1+((Number)em.createQuery("select count(m) from Match m where m.bracketId=:b").setParameter("b",bracketId).getSingleResult()).intValue();
            Bracket bracket=em.find(Bracket.class,bracketId,LockModeType.PESSIMISTIC_WRITE);bracket.status="DANG_DAU";
            // A replay must not reuse exactly the previous question set when another set is available.
            if(m.attemptNumber>1){
                Set<Long> old=new HashSet<>(em.createQuery("select q.questionId from MatchQuestion q, Match m where q.matchId=m.id and m.bracketId=:b",Long.class).setParameter("b",bracketId).getResultList());
                var fresh=bank.stream().filter(q->!old.contains(q.id)).toList();if(fresh.size()>=needed)bank=new ArrayList<>(fresh);
                else throw ApiException.bad("Cần bổ sung câu hỏi mới trước khi đấu lại cặp này.");
            }
        }
        persist(m);
        for(int i=0;i<2;i++){Participant p=new Participant();p.matchId=m.id;p.userId=i==0?a:b;p.position=i+1;if("XEP_HANG".equals(type))p.ratingBefore=user(p.userId).rating;persist(p);}
        List<MatchQuestion> snapshots=new ArrayList<>();
        for(int i=0;i<needed;i++)snapshots.add(snapshot(m.id,bank.get(i),i+1,"GIAI_DAU".equals(type)&&i>=10?"PHU":"CHINH"));
        if(roomId!=null)room(roomId).status="DANG_DAU";
        return new CreatedMatch(m,snapshots);
    }
    private MatchQuestion snapshot(long matchId,Question q,int order,String kind){
        MatchQuestion s=new MatchQuestion();s.matchId=matchId;s.questionId=q.id;s.orderNumber=order;s.kind=kind;s.content=q.content;s.optionA=q.optionA;s.optionB=q.optionB;s.optionC=q.optionC;s.optionD=q.optionD;s.correctOption=q.correctOption;s.difficulty=q.difficulty;s.explanation=q.explanation;return persist(s);
    }
    public MatchQuestion appendQuestion(long matchId,int order){
        List<Question> bank=list("select q from Question q where q.status='DANG_DUNG'",Question.class);if(bank.isEmpty())throw ApiException.bad("Không còn câu hỏi hợp lệ.");
        Collections.shuffle(bank);return snapshot(matchId,bank.get(0),order,"CHINH");
    }
    public Attempt issue(long question,long user,Instant now,Instant deadline){
        Attempt a=new Attempt();a.matchQuestionId=question;a.userId=user;a.issuedAt=now;a.deadline=deadline;a.status="DANG_MO";return persist(a);
    }
    public boolean accept(long id,String option,long elapsed,Instant at){
        return em.createQuery("update Attempt a set a.status='DA_TRA_LOI',a.submittedOption=:o,a.elapsedNs=:n,a.answeredAt=:t where a.id=:id and a.status='DANG_MO'").setParameter("o",option).setParameter("n",elapsed).setParameter("t",at).setParameter("id",id).executeUpdate()==1;
    }
    public void score(long attemptId,boolean correct,int points,boolean expired){
        Attempt a=em.find(Attempt.class,attemptId,LockModeType.PESSIMISTIC_WRITE);if(a.scored)return;
        a.correct=correct;a.points=points;a.scored=true;if(expired)a.status="HET_GIO";
        MatchQuestion q=em.find(MatchQuestion.class,a.matchQuestionId);
        Participant p=list("select p from Participant p where p.matchId=:m and p.userId=:u",Participant.class,"m",q.matchId,"u",a.userId).get(0);
        p.score+=points;if(correct){p.correctCount++;p.correctTimeNs+=a.elapsedNs;}
    }
    public void connection(long match,long player,Instant at){
        em.createQuery("update Participant p set p.disconnectedAt=:t where p.matchId=:m and p.userId=:u").setParameter("t",at).setParameter("m",match).setParameter("u",player).executeUpdate();
    }
    public boolean finish(long matchId,String status,Long winner,String reason,Instant now){
        Match m=em.find(Match.class,matchId,LockModeType.PESSIMISTIC_WRITE);
        if(!"DANG_DAU".equals(m.status))return false;
        var participants=list("select p from Participant p where p.matchId=:m order by p.position",Participant.class,"m",matchId);
        if(winner!=null && participants.stream().noneMatch(p->p.userId==winner))throw new IllegalArgumentException("Winner is not in match");
        m.status=status;m.winnerId=winner;m.endReason=reason;m.endedAt=now;
        for(Participant p:participants)p.result=!"KET_THUC".equals(status)?status:winner==null?"HOA":p.userId==winner?"THANG":"THUA";
        em.createQuery("update Attempt a set a.status='DONG' where a.status='DANG_MO' and a.matchQuestionId in (select q.id from MatchQuestion q where q.matchId=:m)").setParameter("m",matchId).executeUpdate();
        if("XEP_HANG".equals(m.type)&&"KET_THUC".equals(status)){
            var ids=participants.stream().map(p->p.userId).sorted().toList();Map<Long,User> locked=new HashMap<>();
            for(Long id:ids)locked.put(id,em.find(User.class,id,LockModeType.PESSIMISTIC_WRITE));
            User a=locked.get(participants.get(0).userId),b=locked.get(participants.get(1).userId);
            int delta=Rules.eloDelta(a.rating,b.rating,winner==null?.5:Objects.equals(winner,a.id)?1:0);
            for(int i=0;i<2;i++){
                Participant p=participants.get(i);User u=locked.get(p.userId);int d=i==0?delta:-delta;
                RatingHistory h=new RatingHistory();h.matchId=matchId;h.userId=u.id;h.before=u.rating;h.delta=d;h.after=u.rating+d;h.updatedAt=now;persist(h);p.ratingBefore=h.before;p.ratingAfter=h.after;u.rating=h.after;u.updatedAt=now;
            }
        }
        if(m.roomId!=null){Room r=room(m.roomId);r.status="CHO";roomMembers(r.id).forEach(member->member.ready=false);}
        if(m.bracketId!=null){
            Bracket bracket=em.find(Bracket.class,m.bracketId,LockModeType.PESSIMISTIC_WRITE);
            if(!"KET_THUC".equals(status)||winner==null){bracket.status="CHO_DAU_LAI";}
            else{
                bracket.status="HOAN_THANH";bracket.winnerId=winner;
                var next=list("select b from Bracket b where b.tournamentId=:t and b.round=:r and b.position=:p",Bracket.class,"t",bracket.tournamentId,"r",bracket.round+1,"p",(bracket.position+1)/2);
                for(TournamentMember member:list("select p from TournamentMember p where p.tournamentId=:t and (p.userId=:a or p.userId=:b)",TournamentMember.class,"t",bracket.tournamentId,"a",bracket.playerOne,"b",bracket.playerTwo))if(member.userId!=winner)member.status="BI_LOAI";
                if(next.isEmpty()){
                    Tournament t=em.find(Tournament.class,bracket.tournamentId);t.status="KET_THUC";t.endedAt=now;t.championId=winner;
                    list("select p from TournamentMember p where p.tournamentId=:t and p.userId=:u",TournamentMember.class,"t",t.id,"u",winner).get(0).status="VO_DICH";
                } else if(bracket.position%2==1)next.get(0).playerOne=winner;else next.get(0).playerTwo=winner;
            }
        }
        return true;
    }
    public void recoverInterrupted(){
        for(Match m:list("select m from Match m where m.status in ('CHO','DANG_DAU')",Match.class)){
            m.status="GIAN_DOAN";m.endedAt=Instant.now();m.endReason="SERVER_KHOI_DONG_LAI";
            em.createQuery("update Participant p set p.result='GIAN_DOAN' where p.matchId=:m").setParameter("m",m.id).executeUpdate();
            em.createQuery("update Attempt a set a.status='DONG' where a.status='DANG_MO' and a.matchQuestionId in (select q.id from MatchQuestion q where q.matchId=:m)").setParameter("m",m.id).executeUpdate();
            if(m.bracketId!=null){Bracket b=em.find(Bracket.class,m.bracketId);if(!"HOAN_THANH".equals(b.status))b.status="CHO_DAU_LAI";}
        }
        em.createQuery("delete from RoomMember").executeUpdate();em.createQuery("update Room r set r.status='DONG' where r.status<>'DONG'").executeUpdate();
    }
    public Map<String,Object> profile(long userId){
        User u=user(userId);var p=list("select p from Participant p, Match m where p.matchId=m.id and p.userId=:u and m.status='KET_THUC'",Participant.class,"u",userId);
        long wins=p.stream().filter(x->"THANG".equals(x.result)).count(),losses=p.stream().filter(x->"THUA".equals(x.result)).count();
        return Views.map("user",Views.self(u),"stats",Views.map("matches",p.size(),"wins",wins,"losses",losses,"draws",p.size()-wins-losses));
    }
    public List<Map<String,Object>> rankings(){
        return em.createQuery("select u from User u where u.status='HOAT_DONG' and u.role='USER' order by u.rating desc,u.id",User.class).setMaxResults(50).getResultList().stream().map(Views::user).toList();
    }
    public List<Map<String,Object>> history(long userId){
        var rows=em.createQuery("select m from Match m, Participant p where p.matchId=m.id and p.userId=:u order by m.id desc",Match.class).setParameter("u",userId).setMaxResults(50).getResultList();
        return rows.stream().map(this::matchSummary).toList();
    }
    private Map<String,Object> matchSummary(Match m){
        return Views.map("id",m.id,"mode",m.mode,"type",m.type,"status",m.status,"winnerId",m.winnerId,"reason",m.endReason,"startedAt",m.startedAt,"endedAt",m.endedAt,"players",list("select p from Participant p where p.matchId=:m order by p.position",Participant.class,"m",m.id).stream().map(p->Views.map("user",Views.user(user(p.userId)),"score",p.score,"result",p.result,"correct",p.correctCount,"correctTimeMs",p.correctTimeNs/1_000_000.0,"ratingBefore",p.ratingBefore,"ratingAfter",p.ratingAfter)).toList());
    }
    public Map<String,Object> matchDetail(long id,long viewer){
        Match m=em.find(Match.class,id);if(m==null)throw ApiException.missing();
        if(list("select p from Participant p where p.matchId=:m and p.userId=:u",Participant.class,"m",id,"u",viewer).isEmpty())throw new ApiException(403,"Bạn không tham gia trận này.");
        var result=matchSummary(m);
        if(!List.of("KET_THUC","HUY","GIAN_DOAN").contains(m.status))return result;
        var questions=list("select q from MatchQuestion q where q.matchId=:m order by q.orderNumber",MatchQuestion.class,"m",id);
        var attempts=list("select a from Attempt a, MatchQuestion q where a.matchQuestionId=q.id and q.matchId=:m",Attempt.class,"m",id);
        Map<Long,List<Attempt>> byQuestion=new HashMap<>();for(Attempt attempt:attempts)byQuestion.computeIfAbsent(attempt.matchQuestionId,k->new ArrayList<>()).add(attempt);
        result.put("questions",questions.stream().filter(q->byQuestion.containsKey(q.id)).map(q->{var v=Views.question(q);v.put("correctOption",q.correctOption);v.put("explanation",q.explanation);v.put("attempts",byQuestion.get(q.id).stream().map(a->Views.map("userId",a.userId,"option",a.submittedOption,"correct",a.correct,"points",a.points,"status",a.status,"elapsedMs",a.elapsedNs==null?null:a.elapsedNs/1_000_000.0)).toList());return v;}).toList());return result;
    }
    public Tournament createTournament(long owner,String name,int capacity,Instant now){
        if(name==null||name.isBlank()||name.trim().length()>120||!(capacity==4||capacity==8))throw ApiException.bad("Tên giải hợp lệ và số người phải là 4 hoặc 8.");
        Tournament t=new Tournament();t.code=code();t.name=name.trim();t.capacity=capacity;t.ownerId=owner;t.status="CHO";t.createdAt=now;return persist(t);
    }
    public Tournament tournament(long id){Tournament t=em.find(Tournament.class,id);if(t==null)throw ApiException.missing();return t;}
    public Tournament joinTournament(long userId,String code,Instant now){
        var found=list("select t from Tournament t where t.code=:c",Tournament.class,"c",code.trim().toUpperCase(Locale.ROOT));if(found.isEmpty())throw ApiException.bad("Không tìm thấy mã giải.");
        Tournament t=found.get(0);em.lock(t,LockModeType.PESSIMISTIC_WRITE);if(!"CHO".equals(t.status))throw ApiException.bad("Giải không còn nhận đăng ký.");
        var members=tournamentMembers(t.id);if(members.stream().anyMatch(p->p.userId==userId))return t;
        if(members.size()>=t.capacity)throw ApiException.bad("Giải đã đủ người.");
        TournamentMember p=new TournamentMember();p.tournamentId=t.id;p.userId=userId;p.registrationOrder=members.stream().mapToInt(x->x.registrationOrder).max().orElse(0)+1;p.status="DANG_KY";p.joinedAt=now;persist(p);return t;
    }
    public List<TournamentMember> tournamentMembers(long id){return list("select p from TournamentMember p where p.tournamentId=:t order by p.registrationOrder",TournamentMember.class,"t",id);}
    public List<Long> cancelTournament(long id,long owner){
        Tournament t=em.find(Tournament.class,id,LockModeType.PESSIMISTIC_WRITE);if(t==null)throw ApiException.missing();
        if(t.ownerId!=owner)throw new ApiException(403,"Chỉ chủ giải được hủy giải đấu.");
        if(!"CHO".equals(t.status))throw ApiException.bad("Chỉ được hủy giải đấu đang chờ bắt đầu.");
        if(!list("select b from Bracket b where b.tournamentId=:t",Bracket.class,"t",id).isEmpty())throw ApiException.bad("Không thể xóa giải đã có nhánh đấu.");
        var members=tournamentMembers(id);Set<Long> recipients=new LinkedHashSet<>();recipients.add(owner);
        for(TournamentMember member:members){recipients.add(member.userId);em.remove(member);}
        em.flush(); // Remove referencing registrations before the tournament's foreign-key target.
        em.remove(t);
        return new ArrayList<>(recipients);
    }
    public void leaveTournament(long id,long user){
        Tournament t=em.find(Tournament.class,id,LockModeType.PESSIMISTIC_WRITE);if(t==null)throw ApiException.missing();
        if(t.ownerId==user)throw ApiException.bad("Chủ giải không thể rời giải. Hãy dùng Hủy giải đấu.");
        if(!"CHO".equals(t.status))throw ApiException.bad("Chỉ được rời giải đấu đang chờ bắt đầu.");
        TournamentMember member=tournamentMembers(id).stream().filter(p->p.userId==user).findFirst().orElseThrow(()->new ApiException(403,"Bạn chưa tham gia giải đấu này."));
        em.remove(member);
    }
    public void startTournament(long id,long owner,Instant now){
        Tournament t=tournament(id);em.lock(t,LockModeType.PESSIMISTIC_WRITE);
        if(t.ownerId!=owner)throw new ApiException(403,"Chỉ chủ giải được bắt đầu.");
        if(!"CHO".equals(t.status))throw ApiException.bad("Giải không ở trạng thái chờ.");
        var members=tournamentMembers(id);if(members.size()!=t.capacity)throw ApiException.bad("Cần đủ "+t.capacity+" người đăng ký.");
        t.status="DANG_DAU";t.startedAt=now;members.forEach(p->p.status="DANG_DAU");
        int round=1;
        for(int count=t.capacity/2;count>=1;count/=2,round++)for(int i=1;i<=count;i++){
            Bracket b=new Bracket();b.tournamentId=id;b.round=round;b.position=i;b.status="CHO";
            if(round==1){b.playerOne=members.get((i-1)*2).userId;b.playerTwo=members.get((i-1)*2+1).userId;}persist(b);
        }
    }
    public List<Bracket> readyBrackets(){return list("select b from Bracket b, Tournament t where b.tournamentId=t.id and t.status='DANG_DAU' and b.status in ('CHO','CHO_DAU_LAI') and b.playerOne is not null and b.playerTwo is not null order by b.id",Bracket.class);}
    public Map<String,Object> tournamentView(long id){
        Tournament t=tournament(id);
        return Views.map("id",t.id,"name",t.name,"code",t.code,"capacity",t.capacity,"ownerId",t.ownerId,"status",t.status,"champion",t.championId==null?null:Views.user(user(t.championId)),"players",tournamentMembers(id).stream().map(p->Views.map("user",Views.user(user(p.userId)),"status",p.status)).toList(),"brackets",list("select b from Bracket b where b.tournamentId=:t order by b.round,b.position",Bracket.class,"t",id).stream().map(b->Views.map("id",b.id,"round",b.round,"position",b.position,"status",b.status,"playerOne",b.playerOne==null?null:Views.user(user(b.playerOne)),"playerTwo",b.playerTwo==null?null:Views.user(user(b.playerTwo)),"winnerId",b.winnerId)).toList());
    }
    public Map<String,Object> tournamentViewFor(long id,long viewer){
        tournament(id);
        if(list("select p from TournamentMember p where p.tournamentId=:t and p.userId=:u",TournamentMember.class,"t",id,"u",viewer).isEmpty())throw new ApiException(403,"Bạn chưa tham gia giải đấu này.");
        return tournamentView(id);
    }
    public List<Map<String,Object>> tournaments(long viewer){return em.createQuery("select t from Tournament t where exists (select p.id from TournamentMember p where p.tournamentId=t.id and p.userId=:viewer) order by t.id desc",Tournament.class).setParameter("viewer",viewer).getResultList().stream().map(t->tournamentView(t.id)).toList();}
    public Map<String,Object> adminUsers(int page,int size,Long id,String role,String status,String search){
        validatePage(page,size,id);validateFilter(role,Set.of("USER","ADMIN"));validateFilter(status,Set.of("HOAT_DONG","KHOA"));
        StringBuilder where=new StringBuilder(" where 1=1");Map<String,Object> params=new LinkedHashMap<>();
        if(id!=null){where.append(" and u.id=:id");params.put("id",id);}
        if(present(role)){where.append(" and u.role=:role");params.put("role",role);}
        if(present(status)){where.append(" and u.status=:status");params.put("status",status);}
        if(present(search)){where.append(" and (lower(u.username) like :search escape '!' or lower(u.displayName) like :search escape '!')");params.put("search",likeTerm(search));}
        return page("User","u",where.toString(),params,User.class,page,size,Views::user);
    }
    public void userStatus(long id,String status,long admin){if(id==admin)throw ApiException.bad("Không tự khóa tài khoản quản trị hiện tại.");if(!List.of("HOAT_DONG","KHOA").contains(status))throw ApiException.bad("Trạng thái không hợp lệ.");User u=em.find(User.class,id,LockModeType.PESSIMISTIC_WRITE);if(u==null)throw ApiException.missing();u.status=status;u.updatedAt=Instant.now();}
    public Map<String,Object> adminQuestions(int page,int size,Long id,String difficulty,String status,String search){
        validatePage(page,size,id);validateFilter(difficulty,Set.of("DE","TRUNG_BINH","KHO"));validateFilter(status,Set.of("DANG_DUNG","TAM_AN"));
        StringBuilder where=new StringBuilder(" where 1=1");Map<String,Object> params=new LinkedHashMap<>();
        if(id!=null){where.append(" and q.id=:id");params.put("id",id);}
        if(present(difficulty)){where.append(" and q.difficulty=:difficulty");params.put("difficulty",difficulty);}
        if(present(status)){where.append(" and q.status=:status");params.put("status",status);}
        if(present(search)){where.append(" and lower(q.content) like :search escape '!'");params.put("search",likeTerm(search));}
        return page("Question","q",where.toString(),params,Question.class,page,size,Views::adminQuestion);
    }
    private boolean present(String value){return value!=null&&!value.isBlank();}
    private void validateFilter(String value,Set<String> allowed){if(present(value)&&!allowed.contains(value))throw ApiException.bad("Giá trị bộ lọc không hợp lệ.");}
    private void validatePage(int page,int size,Long id){if(page<0||!Set.of(0,10,25,50,100).contains(size)||id!=null&&id<=0)throw ApiException.bad("Trang bắt đầu từ 0; size là 10, 25, 50, 100 hoặc 0 (tất cả); ID phải là số dương.");}
    private String likeTerm(String input){if(input.length()>120)throw ApiException.bad("Từ khóa tối đa 120 ký tự.");return "%"+input.trim().toLowerCase(Locale.ROOT).replace("!","!!").replace("%","!%").replace("_","!_")+"%";}
    private <T> Map<String,Object> page(String entity,String alias,String where,Map<String,Object> params,Class<T> type,int requestedPage,int size,java.util.function.Function<T,Map<String,Object>> view){
        var count=em.createQuery("select count("+alias+") from "+entity+" "+alias+where,Long.class);params.forEach(count::setParameter);long total=count.getSingleResult();
        int pages=size==0?(total==0?0:1):(int)((total+size-1)/size);int number=size==0?0:Math.min(requestedPage,Math.max(0,pages-1));
        var query=em.createQuery("select "+alias+" from "+entity+" "+alias+where+" order by "+alias+".id desc",type);params.forEach(query::setParameter);
        if(size>0){query.setFirstResult(number*size);query.setMaxResults(size);}
        return Views.map("items",query.getResultList().stream().map(view).toList(),"number",number,"size",size,"totalElements",total,"totalPages",pages,"first",number==0,"last",pages==0||number>=pages-1);
    }
    public Question saveQuestion(Long id,Question input){
        if(input.content==null||input.content.isBlank()||input.content.length()>2000||input.explanation==null||input.explanation.isBlank()||input.explanation.length()>4000)throw ApiException.bad("Cần nội dung và lời giải hợp lệ.");
        if(input.correctOption==null||!input.correctOption.matches("[ABCD]")||!List.of("DE","TRUNG_BINH","KHO").contains(input.difficulty))throw ApiException.bad("Đáp án hoặc độ khó không hợp lệ.");
        if(new HashSet<>(List.of(input.optionA,input.optionB,input.optionC,input.optionD)).size()!=4)throw ApiException.bad("Bốn lựa chọn phải khác nhau.");
        try{
            int value=MathExpression.evaluate(input.content);
            int selected=switch(input.correctOption){case "A"->input.optionA;case "B"->input.optionB;case "C"->input.optionC;default->input.optionD;};
            if(value!=selected)throw new IllegalArgumentException("Wrong key");
        }catch(IllegalArgumentException|ArithmeticException e){throw ApiException.bad("Biểu thức cần dùng số nguyên, + − × ÷ và ngoặc; phép chia phải chia hết và đáp án được chọn phải đúng.");}
        Question q=id==null?new Question():em.find(Question.class,id);if(q==null)throw ApiException.missing();
        q.content=input.content.trim();q.optionA=input.optionA;q.optionB=input.optionB;q.optionC=input.optionC;q.optionD=input.optionD;q.correctOption=input.correctOption;q.explanation=input.explanation.trim();q.difficulty=input.difficulty;q.status="TAM_AN".equals(input.status)?"TAM_AN":"DANG_DUNG";q.updatedAt=Instant.now();if(id==null){q.createdAt=q.updatedAt;persist(q);}return q;
    }
    public void hideQuestion(long id){Question q=em.find(Question.class,id);if(q==null)throw ApiException.missing();q.status="TAM_AN";q.updatedAt=Instant.now();}
    public Map<String,Object> adminStats(){return Views.map("users",em.createQuery("select count(u) from User u").getSingleResult(),"questions",em.createQuery("select count(q) from Question q").getSingleResult(),"matches",em.createQuery("select count(m) from Match m").getSingleResult(),"tournaments",em.createQuery("select count(t) from Tournament t").getSingleResult());}
}
