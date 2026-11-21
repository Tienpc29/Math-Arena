package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent nguoi_choi_tran record. API responses must use DTOs, not entities. */
@Entity
@Table(name="nguoi_choi_tran")
public class Participant {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_ban_ghi")
    public Long id;
    @Column(name="ma_tran_dau")
    public long matchId;
    @Column(name="ma_nguoi_dung")
    public long userId;
    @Column(name="vi_tri")
    public int position;
    @Column(name="so_diem")
    public int score;
    @Column(name="so_cau_dung")
    public int correctCount;
    @Column(name="tong_thoi_gian_dung_ns")
    public long correctTimeNs;
    @Column(name="ket_qua", length=20)
    public String result;
    @Column(name="diem_xep_hang_truoc")
    public Integer ratingBefore;
    @Column(name="diem_xep_hang_sau")
    public Integer ratingAfter;
    @Column(name="luc_mat_ket_noi")
    public Instant disconnectedAt;
}
