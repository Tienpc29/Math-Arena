package vn.ptit.matharena.service;

import java.time.Instant;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.ptit.matharena.dto.*;
import vn.ptit.matharena.entity.User;
import vn.ptit.matharena.repository.UserRepository;
import vn.ptit.matharena.security.JwtService;

@Service
public class AccountService {
    private final UserRepository users; private final PasswordEncoder passwords; private final JwtService tokens;
    public AccountService(UserRepository users,PasswordEncoder passwords,JwtService tokens){this.users=users;this.passwords=passwords;this.tokens=tokens;}
    @Transactional public Map<String,Object> register(String username,String email,String password,String displayName){
        username=username.trim().toLowerCase(Locale.ROOT);email=email.trim().toLowerCase(Locale.ROOT);displayName=displayName.trim();
        if(!username.matches("[a-z0-9_]{3,30}"))throw ApiException.bad("Tên đăng nhập gồm 3–30 chữ thường, số hoặc dấu gạch dưới.");
        if(!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length()>120)throw ApiException.bad("Email không hợp lệ.");
        if(password.length()<8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw ApiException.bad("Mật khẩu tối thiểu 8 ký tự, tối đa 72 byte.");
        if(displayName.isBlank() || displayName.length()>80)throw ApiException.bad("Tên hiển thị cần có 1–80 ký tự.");
        if(users.existsByUsername(username)||users.existsByEmail(email))throw ApiException.bad("Tên đăng nhập hoặc email đã được sử dụng.");
        User u=new User();u.username=username;u.email=email;u.passwordHash=passwords.encode(password);u.displayName=displayName;u.role="USER";u.status="HOAT_DONG";u.rating=1000;u.createdAt=Instant.now();u.updatedAt=u.createdAt;users.saveAndFlush(u);
        return session(u);
    }
    public Map<String,Object> login(String username,String password){
        User u=users.findByUsername(username.trim().toLowerCase(Locale.ROOT)).orElse(null);
        if(u==null || !passwords.matches(password,u.passwordHash))throw new ApiException(401,"Tên đăng nhập hoặc mật khẩu không đúng.");
        if(!"HOAT_DONG".equals(u.status))throw new ApiException(403,"Tài khoản đã bị khóa.");
        return session(u);
    }
    private Map<String,Object> session(User u){return Views.map("token",tokens.issue(u.id,u.authVersion),"user",Views.self(u));}
    @Transactional public Map<String,Object> rename(long id,String name){
        User u=users.findForUpdate(id).orElseThrow(ApiException::missing);
        if(name==null||name.isBlank()||name.trim().length()>80)throw ApiException.bad("Tên hiển thị không hợp lệ.");
        u.displayName=name.trim();u.updatedAt=Instant.now();return Views.user(u);
    }
    @Transactional public Map<String,Object> setAvatar(long id,String url){
        User u=users.findForUpdate(id).orElseThrow(ApiException::missing);u.avatar=url;u.updatedAt=Instant.now();return Views.user(u);
    }
    @Transactional public void changePassword(long id,String current,String next,String confirmation){
        User u=users.findForUpdate(id).orElseThrow(ApiException::missing);
        if(current==null||!passwords.matches(current,u.passwordHash))throw ApiException.bad("Mật khẩu hiện tại không đúng.");
        if(next==null||next.length()<8||next.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw ApiException.bad("Mật khẩu mới tối thiểu 8 ký tự, tối đa 72 byte.");
        if(!next.equals(confirmation))throw ApiException.bad("Xác nhận mật khẩu mới không khớp.");
        if(passwords.matches(next,u.passwordHash))throw ApiException.bad("Mật khẩu mới phải khác mật khẩu hiện tại.");
        u.passwordHash=passwords.encode(next);u.authVersion++;u.updatedAt=Instant.now();
    }
}
