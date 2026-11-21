package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent lich_su_xep_hang record. API responses must use DTOs, not entities. */
@Entity
@Table(name="lich_su_xep_hang")
public class RatingHistory {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_ban_ghi")
    public Long id;
    @Column(name="ma_tran_dau")
    public long matchId;
    @Column(name="ma_nguoi_dung")
    public long userId;
    @Column(name="diem_truoc")
    public int before;
    @Column(name="diem_thay_doi")
    public int delta;
    @Column(name="diem_sau")
    public int after;
    @Column(name="luc_cap_nhat")
    public Instant updatedAt;
}
