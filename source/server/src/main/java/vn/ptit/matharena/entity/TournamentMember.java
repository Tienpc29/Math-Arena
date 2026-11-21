package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent thanh_vien_giai_dau record. API responses must use DTOs, not entities. */
@Entity
@Table(name="thanh_vien_giai_dau")
public class TournamentMember {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_ban_ghi")
    public Long id;
    @Column(name="ma_giai_dau")
    public long tournamentId;
    @Column(name="ma_nguoi_dung")
    public long userId;
    @Column(name="thu_tu_dang_ky")
    public int registrationOrder;
    @Column(name="trang_thai", length=20)
    public String status;
    @Column(name="luc_tham_gia")
    public Instant joinedAt;
}
