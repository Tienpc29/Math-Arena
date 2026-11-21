package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent phong_choi record. API responses must use DTOs, not entities. */
@Entity
@Table(name="phong_choi")
public class Room {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_phong")
    public Long id;
    @Column(name="ma_tham_gia", length=12)
    public String code;
    @Column(name="ma_chu_phong")
    public long ownerId;
    @Column(name="che_do", length=20)
    public String mode;
    @Column(name="trang_thai", length=20)
    public String status;
    @Column(name="ngay_tao")
    public Instant createdAt;
}
