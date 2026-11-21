package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent nguoi_dung record. API responses must use DTOs, not entities. */
@Entity
@Table(name="nguoi_dung")
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_nguoi_dung")
    public Long id;
    @Column(name="ten_dang_nhap", length=50)
    public String username;
    @Column(name="thu_dien_tu", length=120)
    public String email;
    @Column(name="mat_khau", length=255)
    public String passwordHash;
    @Column(name="phien_xac_thuc")
    public int authVersion;
    @Column(name="ten_hien_thi", length=80)
    public String displayName;
    @Column(name="anh_dai_dien", length=500)
    public String avatar;
    @Column(name="vai_tro", length=15)
    public String role;
    @Column(name="diem_xep_hang")
    public int rating;
    @Column(name="trang_thai", length=20)
    public String status;
    @Column(name="ngay_tao")
    public Instant createdAt;
    @Column(name="ngay_cap_nhat")
    public Instant updatedAt;
}
