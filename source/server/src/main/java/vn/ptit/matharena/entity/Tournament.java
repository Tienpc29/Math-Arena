package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent giai_dau record. API responses must use DTOs, not entities. */
@Entity
@Table(name="giai_dau")
public class Tournament {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_giai_dau")
    public Long id;
    @Column(name="ma_tham_gia", length=12)
    public String code;
    @Column(name="ten_giai", length=120)
    public String name;
    @Column(name="ma_nguoi_tao")
    public long ownerId;
    @Column(name="so_nguoi_toi_da")
    public int capacity;
    @Column(name="trang_thai", length=20)
    public String status;
    @Column(name="luc_tao")
    public Instant createdAt;
    @Column(name="luc_bat_dau")
    public Instant startedAt;
    @Column(name="luc_ket_thuc")
    public Instant endedAt;
    @Column(name="ma_vo_dich")
    public Long championId;
}
