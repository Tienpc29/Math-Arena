package vn.ptit.matharena.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.ptit.matharena.repository.UserRepository;

@Component
public class JwtFilter extends OncePerRequestFilter {
    private final JwtService tokens; private final UserRepository users;
    public JwtFilter(JwtService tokens,UserRepository users){this.tokens=tokens;this.users=users;}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        String auth=request.getHeader("Authorization");
        if(auth!=null && auth.startsWith("Bearer ")) {
            JwtService.Claims claims=tokens.verify(auth.substring(7));
            if(claims!=null) users.findById(claims.userId()).filter(u->"HOAT_DONG".equals(u.status)&&u.authVersion==claims.authVersion()).ifPresent(u->{
                var principal=new PlayerPrincipal(u.id,u.username,u.role,u.authVersion);
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal,null,List.of(new SimpleGrantedAuthority("ROLE_"+u.role))));
            });
        }
        chain.doFilter(request,response);
    }
}
