package vn.ptit.matharena.dto;

import java.util.*;
import vn.ptit.matharena.entity.User;
import vn.ptit.matharena.entity.MatchQuestion;
import vn.ptit.matharena.entity.Question;

/** Explicit response shapes prevent accidentally exposing password hashes or answers. */
public final class Views {
    private Views() {}
    public static Map<String,Object> map(Object... entries) {
        Map<String,Object> result = new LinkedHashMap<>();
        for (int i=0; i<entries.length; i+=2) result.put((String)entries[i], entries[i+1]);
        return result;
    }
    public static Map<String,Object> user(User u) {
        return map("id",u.id,"username",u.username,"displayName",u.displayName,"avatar",u.avatar,
                "rating",u.rating,"role",u.role,"status",u.status,"createdAt",u.createdAt);
    }
    /** Contact details are returned only to the authenticated account, never in public rosters. */
    public static Map<String,Object> self(User u) {
        var result=user(u);result.put("email",u.email);return result;
    }
    public static Map<String,Object> question(MatchQuestion q) {
        return map("matchQuestionId",q.id,"order",q.orderNumber,"kind",q.kind,"content",q.content,
                "difficulty",q.difficulty,"options",List.of(q.optionA,q.optionB,q.optionC,q.optionD));
    }
    public static Map<String,Object> adminQuestion(Question q) {
        return map("id",q.id,"content",q.content,"optionA",q.optionA,"optionB",q.optionB,"optionC",q.optionC,
                "optionD",q.optionD,"correctOption",q.correctOption,"difficulty",q.difficulty,"explanation",q.explanation,"status",q.status);
    }
}
