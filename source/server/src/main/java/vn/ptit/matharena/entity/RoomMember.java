package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent thanh_vien_phong record. API responses must use DTOs, not entities. */
@Entity
@Table(name="thanh_vien_phong")
public class RoomMember {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_ban_ghi")
    public Long id;
    @Column(name="ma_phong")
    public long roomId;
    @Column(name="ma_nguoi_dung")
    public long userId;
    @Column(name="da_san_sang")
    public boolean ready;
    @Column(name="luc_tham_gia")
    public Instant joinedAt;
}
