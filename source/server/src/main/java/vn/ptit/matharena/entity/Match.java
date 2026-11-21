package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent tran_dau record. API responses must use DTOs, not entities. */
@Entity
@Table(name="tran_dau")
public class Match {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_tran_dau")
    public Long id;
    @Column(name="ma_phong")
    public Long roomId;
    @Column(name="ma_cap_dau")
    public Long bracketId;
    @Column(name="lan_thu")
    public int attemptNumber;
    @Column(name="che_do", length=20)
    public String mode;
    @Column(name="loai_tran", length=20)
    public String type;
    @Column(name="trang_thai", length=20)
    public String status;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name="cau_hinh_luat")
    public Map<String,Object> rules;
    @Column(name="ngay_tao")
    public Instant createdAt;
    @Column(name="luc_bat_dau")
    public Instant startedAt;
    @Column(name="luc_het_han")
    public Instant deadline;
    @Column(name="luc_ket_thuc")
    public Instant endedAt;
    @Column(name="ma_nguoi_thang")
    public Long winnerId;
    @Column(name="ly_do_ket_thuc", length=40)
    public String endReason;
}
