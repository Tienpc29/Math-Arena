package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent cau_hoi_tran record. API responses must use DTOs, not entities. */
@Entity
@Table(name="cau_hoi_tran")
public class MatchQuestion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_cau_hoi_tran")
    public Long id;
    @Column(name="ma_tran_dau")
    public long matchId;
    @Column(name="ma_cau_hoi")
    public long questionId;
    @Column(name="thu_tu")
    public int orderNumber;
    @Column(name="loai_cau", length=15)
    public String kind;
    @Column(name="noi_dung", columnDefinition="TEXT")
    public String content;
    @Column(name="lua_chon_a")
    public int optionA;
    @Column(name="lua_chon_b")
    public int optionB;
    @Column(name="lua_chon_c")
    public int optionC;
    @Column(name="lua_chon_d")
    public int optionD;
    @Column(name="lua_chon_dung", length=1)
    public String correctOption;
    @Column(name="muc_do", length=15)
    public String difficulty;
    @Column(name="giai_thich", columnDefinition="TEXT")
    public String explanation;
}
