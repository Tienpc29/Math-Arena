package vn.ptit.matharena.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import java.time.Duration;
import vn.ptit.matharena.dto.*;
import vn.ptit.matharena.entity.Question;
import vn.ptit.matharena.security.PlayerPrincipal;
import vn.ptit.matharena.service.*;
import vn.ptit.matharena.websocket.ConnectionHub;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final AccountService accounts;private final PersistenceService store;private final ArenaService arena;private final ConnectionHub hub;private final AvatarService avatars;
    private final ConcurrentHashMap<String,long[]> authLimits=new ConcurrentHashMap<>();
    public ApiController(AccountService a,PersistenceService p,ArenaService e,ConnectionHub h,AvatarService avatars){accounts=a;store=p;arena=e;hub=h;this.avatars=avatars;}
    public record Register(@NotBlank @Size(max=50) String username,@NotBlank @Size(max=120) String email,@NotBlank @Size(max=72) String password,@NotBlank @Size(max=80) String displayName){}
    public record Login(@NotBlank @Size(max=50) String username,@NotBlank @Size(max=72) String password){}
    public record Profile(@NotBlank @Size(max=80) String displayName){}
    public record PasswordChange(@NotBlank @Size(max=72) String currentPassword,@NotBlank @Size(max=72) String newPassword,@NotBlank @Size(max=72) String confirmPassword){}
    public record RoomRequest(@NotBlank String mode){}
    public record CodeRequest(@NotBlank @Size(max=12) String code){}
    public record TournamentRequest(@NotBlank @Size(max=120) String name,int capacity){}
    public record StatusRequest(@NotBlank String status){}
    public record QuestionRequest(@NotBlank @Size(max=2000) String content,int optionA,int optionB,int optionC,int optionD,
            @NotBlank @Pattern(regexp="[ABCD]") String correctOption,@NotBlank @Pattern(regexp="DE|TRUNG_BINH|KHO") String difficulty,
            @NotBlank @Size(max=4000) String explanation,@Pattern(regexp="DANG_DUNG|TAM_AN") String status){
        Question entity(){Question q=new Question();q.content=content;q.optionA=optionA;q.optionB=optionB;q.optionC=optionC;q.optionD=optionD;q.correctOption=correctOption;q.difficulty=difficulty;q.explanation=explanation;q.status=status;return q;}
    }
    @GetMapping("/health") public Object health(){return Views.map("status","ok","application","Math Arena");}
    private void authLimit(HttpServletRequest request){
        long now=System.nanoTime();String key=request.getRemoteAddr();
        if(authLimits.size()>10000)authLimits.entrySet().removeIf(e->now-e.getValue()[0]>60_000_000_000L);
        long[] rate=authLimits.computeIfAbsent(key,k->new long[]{now,0});
        synchronized(rate){if(now-rate[0]>=60_000_000_000L){rate[0]=now;rate[1]=0;}if(++rate[1]>30)throw new ApiException(429,"Quá nhiều lần đăng nhập/đăng ký. Vui lòng chờ một phút.");}
    }
    @PostMapping("/auth/register") public Object register(@Valid @RequestBody Register r,HttpServletRequest req){authLimit(req);return accounts.register(r.username,r.email,r.password,r.displayName);}
    @PostMapping("/auth/login") public Object login(@Valid @RequestBody Login r,HttpServletRequest req){authLimit(req);return accounts.login(r.username,r.password);}
    @PostMapping("/auth/ws-ticket") public Object ticket(@AuthenticationPrincipal PlayerPrincipal p){return Views.map("ticket",hub.issueTicket(p.id(),p.authVersion()),"expiresIn",30);}
    @GetMapping("/me") public Object me(@AuthenticationPrincipal PlayerPrincipal p){return store.profile(p.id());}
    @PutMapping("/me") public Object update(@AuthenticationPrincipal PlayerPrincipal p,@Valid @RequestBody Profile r){return accounts.rename(p.id(),r.displayName);}
    @PostMapping("/me/password") public Object changePassword(@AuthenticationPrincipal PlayerPrincipal p,@Valid @RequestBody PasswordChange r){accounts.changePassword(p.id(),r.currentPassword,r.newPassword,r.confirmPassword);hub.close(p.id());return Views.map("message","Đã đổi mật khẩu. Vui lòng đăng nhập lại.");}
    @PostMapping(value="/me/avatar",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public Object avatar(@AuthenticationPrincipal PlayerPrincipal p,@RequestPart("file") MultipartFile file){return avatars.upload(p.id(),file);}
    @GetMapping("/avatars/{filename}") public ResponseEntity<Resource> avatarImage(@PathVariable String filename){return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable()).body(avatars.image(filename));}
    @GetMapping("/state") public Object state(@AuthenticationPrincipal PlayerPrincipal p){return arena.state(p.id());}
    @PostMapping("/rooms") public Object createRoom(@AuthenticationPrincipal PlayerPrincipal p,@Valid @RequestBody RoomRequest r){return arena.createRoom(p.id(),r.mode);}
    @PostMapping("/rooms/join") public Object joinRoom(@AuthenticationPrincipal PlayerPrincipal p,@Valid @RequestBody CodeRequest r){return arena.joinRoom(p.id(),r.code);}
    @PostMapping("/rooms/leave") public Object leaveRoom(@AuthenticationPrincipal PlayerPrincipal p){arena.leaveRoom(p.id());return Views.map("ok",true);}
    @GetMapping("/rankings") public Object rankings(){return store.rankings();}
    @GetMapping("/matches") public Object history(@AuthenticationPrincipal PlayerPrincipal p){return store.history(p.id());}
    @GetMapping("/matches/{id}") public Object match(@AuthenticationPrincipal PlayerPrincipal p,@PathVariable long id){return store.matchDetail(id,p.id());}
    @GetMapping("/tournaments") public Object tournaments(@AuthenticationPrincipal PlayerPrincipal p){return store.tournaments(p.id());}
    @GetMapping("/tournaments/{id}") public Object tournament(@AuthenticationPrincipal PlayerPrincipal p,@PathVariable long id){return store.tournamentViewFor(id,p.id());}
    @PostMapping("/tournaments") public Object createTournament(@AuthenticationPrincipal PlayerPrincipal p,@Valid @RequestBody TournamentRequest r){return arena.createTournament(p.id(),r.name,r.capacity);}
    @PostMapping("/tournaments/join") public Object joinTournament(@AuthenticationPrincipal PlayerPrincipal p,@Valid @RequestBody CodeRequest r){return arena.joinTournament(p.id(),r.code);}
    @PostMapping("/tournaments/{id}/start") public Object startTournament(@AuthenticationPrincipal PlayerPrincipal p,@PathVariable long id){arena.startTournament(p.id(),id);return store.tournamentView(id);}
    @PostMapping("/tournaments/{id}/cancel") public Object cancelTournament(@AuthenticationPrincipal PlayerPrincipal p,@PathVariable long id){arena.cancelTournament(p.id(),id);return Views.map("ok",true);}
    @PostMapping("/tournaments/{id}/leave") public Object leaveTournament(@AuthenticationPrincipal PlayerPrincipal p,@PathVariable long id){arena.leaveTournament(p.id(),id);return Views.map("ok",true);}
    @GetMapping("/admin/stats") public Object adminStats(){return store.adminStats();}
    @GetMapping("/admin/users") public Object adminUsers(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size,@RequestParam(required=false) Long id,@RequestParam(required=false) String role,@RequestParam(required=false) String status,@RequestParam(required=false) String search){return store.adminUsers(page,size,id,role,status,search);}
    @PutMapping("/admin/users/{id}/status") public Object userStatus(@AuthenticationPrincipal PlayerPrincipal p,@PathVariable long id,@Valid @RequestBody StatusRequest r){store.userStatus(id,r.status,p.id());if("KHOA".equals(r.status))hub.close(id);return Views.map("ok",true);}
    @GetMapping("/admin/questions") public Object questions(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size,@RequestParam(required=false) Long id,@RequestParam(required=false) String difficulty,@RequestParam(required=false) String status,@RequestParam(required=false) String search){return store.adminQuestions(page,size,id,difficulty,status,search);}
    @PostMapping("/admin/questions") public Object createQuestion(@Valid @RequestBody QuestionRequest q){return Views.adminQuestion(store.saveQuestion(null,q.entity()));}
    @PutMapping("/admin/questions/{id}") public Object updateQuestion(@PathVariable long id,@Valid @RequestBody QuestionRequest q){return Views.adminQuestion(store.saveQuestion(id,q.entity()));}
    @DeleteMapping("/admin/questions/{id}") public Object deleteQuestion(@PathVariable long id){store.hideQuestion(id);return Views.map("ok",true);}
}
