package vn.ptit.matharena.service;

import java.time.Instant;
import java.util.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.ptit.matharena.entity.*;
import vn.ptit.matharena.repository.*;

/** Real initial question bank, generated once and persisted; no fake users or scores. */
@Component
public class BootstrapService implements ApplicationRunner {
    private final UserRepository users;private final QuestionRepository questions;private final PasswordEncoder passwords;private final PersistenceService store;
    @Value("${arena.admin-username}") private String admin;
    @Value("${arena.admin-password}") private String password;
    public BootstrapService(UserRepository u,QuestionRepository q,PasswordEncoder p,PersistenceService s){users=u;questions=q;passwords=p;store=s;}
    @Override @Transactional public void run(ApplicationArguments args){
        store.recoverInterrupted();
        if(questions.count()==0){
            Random random=new Random(202609);List<Question> bank=new ArrayList<>();
            for(int i=0;i<600;i++){
                int a=2+random.nextInt(60),b=2+random.nextInt(20),c=1+random.nextInt(15),answer;String content,explanation;
                switch(i%5){
                    case 0 -> {answer=a+b;content=a+" + "+b+" = ?";explanation=a+" + "+b+" = "+answer;}
                    case 1 -> {answer=a-b;content=a+" − "+b+" = ?";explanation=a+" − "+b+" = "+answer;}
                    case 2 -> {answer=b*c;content=b+" × "+c+" = ?";explanation=b+" × "+c+" = "+answer;}
                    case 3 -> {answer=b;content=(a*b)+" ÷ "+a+" = ?";explanation=(a*b)+" ÷ "+a+" = "+answer;}
                    default -> {answer=(a-b)*c;content="("+a+" − "+b+") × "+c+" = ?";explanation="Tính trong ngoặc: "+(a-b)+"; nhân "+c+" được "+answer+".";}
                }
                List<Integer> options=new ArrayList<>(List.of(answer,answer+1+random.nextInt(4),answer-1-random.nextInt(4),answer+6+random.nextInt(8)));Collections.shuffle(options,random);
                Question q=new Question();q.content=content;q.optionA=options.get(0);q.optionB=options.get(1);q.optionC=options.get(2);q.optionD=options.get(3);q.correctOption="ABCD".substring(options.indexOf(answer),options.indexOf(answer)+1);q.explanation=explanation;q.difficulty=i%5<2?"DE":i%5==4?"KHO":"TRUNG_BINH";q.status="DANG_DUNG";q.createdAt=Instant.now();q.updatedAt=q.createdAt;bank.add(q);
            }
            questions.saveAll(bank);
        }
        admin=admin.trim().toLowerCase(Locale.ROOT);
        if(!admin.isBlank()&&!password.isBlank()&&!users.existsByUsername(admin)){
            if(!admin.matches("[a-z0-9_]{3,30}"))throw new IllegalArgumentException("ADMIN_USERNAME must contain 3-30 lowercase letters, digits or underscore");
            if(password.length()<12||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("ADMIN_PASSWORD requires at least 12 characters and at most 72 UTF-8 bytes");
            User u=new User();u.username=admin;u.email=admin+"@math-arena.local";u.passwordHash=passwords.encode(password);u.displayName="Quản trị viên";u.role="ADMIN";u.rating=1000;u.status="HOAT_DONG";u.createdAt=Instant.now();u.updatedAt=u.createdAt;users.save(u);
        }
    }
}
