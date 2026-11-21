package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent cap_dau_giai record. API responses must use DTOs, not entities. */
@Entity
@Table(name="cap_dau_giai")
public class Bracket {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_cap_dau")
    public Long id;
    @Column(name="ma_giai_dau")
    public long tournamentId;
    @Column(name="so_vong")
    public int round;
    @Column(name="thu_tu_cap")
    public int position;
    @Column(name="ma_nguoi_1")
    public Long playerOne;
    @Column(name="ma_nguoi_2")
    public Long playerTwo;
    @Column(name="ma_nguoi_thang")
    public Long winnerId;
    @Column(name="trang_thai", length=20)
    public String status;
}
