package vn.ptit.matharena.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Persistent luot_cau_hoi record. API responses must use DTOs, not entities. */
@Entity
@Table(name="luot_cau_hoi")
public class Attempt {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="ma_luot")
    public Long id;
    @Column(name="ma_cau_hoi_tran")
    public long matchQuestionId;
    @Column(name="ma_nguoi_dung")
    public long userId;
    @Column(name="luc_phat")
    public Instant issuedAt;
    @Column(name="luc_het_han")
    public Instant deadline;
    @Column(name="luc_tra_loi")
    public Instant answeredAt;
    @Column(name="thoi_gian_tra_loi_ns")
    public Long elapsedNs;
    @Column(name="lua_chon_da_gui", length=1)
    public String submittedOption;
    @Column(name="dung_sai")
    public Boolean correct;
    @Column(name="diem_thay_doi")
    public int points;
    @Column(name="trang_thai", length=20)
    public String status;
    @Column(name="da_cham_diem")
    public boolean scored;
}
