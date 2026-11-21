package vn.ptit.matharena.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** HS256 JWT with explicit algorithm, issuer, subject and expiry validation. */
@Service
public class JwtService {
    private final byte[] secret;
    private final ObjectMapper json;
    private final Base64.Encoder encoder=Base64.getUrlEncoder().withoutPadding();
    public JwtService(ObjectMapper json, @Value("${arena.jwt-secret}") String configured) {
        this.json=json;
        if (configured.isBlank()) { secret=new byte[32]; new SecureRandom().nextBytes(secret); }
        else { if(configured.length()<32) throw new IllegalArgumentException("JWT_SECRET requires at least 32 characters"); secret=configured.getBytes(StandardCharsets.UTF_8); }
    }
    public record Claims(long userId, int authVersion) {}
    public String issue(long userId,int authVersion) {
        try {
            long now=Instant.now().getEpochSecond();
            String header=encoder.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
            String body=encoder.encodeToString(json.writeValueAsBytes(Map.of("sub",Long.toString(userId),"iss","math-arena","iat",now,"exp",now+7200,"ver",authVersion)));
            return header+"."+body+"."+encoder.encodeToString(sign(header+"."+body));
        } catch(Exception e) { throw new IllegalStateException("Cannot issue token",e); }
    }
    public Claims verify(String token) {
        try {
            String[] p=token.split("\\.");
            if(p.length!=3 || token.length()>4096) return null;
            Map<?,?> header=json.readValue(Base64.getUrlDecoder().decode(p[0]),Map.class);
            if(!"HS256".equals(header.get("alg"))) return null;
            if(!MessageDigest.isEqual(sign(p[0]+"."+p[1]),Base64.getUrlDecoder().decode(p[2]))) return null;
            Map<?,?> claims=json.readValue(Base64.getUrlDecoder().decode(p[1]),Map.class);
            if(!"math-arena".equals(claims.get("iss")) || !(claims.get("exp") instanceof Number expiry) || expiry.longValue()<=Instant.now().getEpochSecond()) return null;
            if(!(claims.get("ver") instanceof Number version) || version.intValue()<0)return null;
            return new Claims(Long.parseLong((String)claims.get("sub")),version.intValue());
        } catch(Exception e) { return null; }
    }
    private byte[] sign(String input) throws GeneralSecurityException {
        Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));return mac.doFinal(input.getBytes(StandardCharsets.US_ASCII));
    }
}
