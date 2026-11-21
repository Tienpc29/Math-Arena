-- Reviewed Vietnamese schema. Flyway owns schema changes; Hibernate validates it.

CREATE TABLE nguoi_dung (
  ma_nguoi_dung BIGINT AUTO_INCREMENT PRIMARY KEY,
  ten_dang_nhap VARCHAR(50) NOT NULL UNIQUE,
  thu_dien_tu VARCHAR(120) NOT NULL UNIQUE,
  mat_khau VARCHAR(255) NOT NULL,
  ten_hien_thi VARCHAR(80) NOT NULL,
  anh_dai_dien VARCHAR(500),
  vai_tro VARCHAR(15) NOT NULL DEFAULT 'USER' CHECK (vai_tro IN ('USER','ADMIN')),
  diem_xep_hang INT NOT NULL DEFAULT 1000,
  trang_thai VARCHAR(20) NOT NULL DEFAULT 'HOAT_DONG' CHECK (trang_thai IN ('HOAT_DONG','KHOA')),
  ngay_tao DATETIME(3) NOT NULL,
  ngay_cap_nhat DATETIME(3) NOT NULL
);

CREATE TABLE cau_hoi (
  ma_cau_hoi BIGINT AUTO_INCREMENT PRIMARY KEY,
  noi_dung TEXT NOT NULL,
  lua_chon_a INT NOT NULL,
  lua_chon_b INT NOT NULL,
  lua_chon_c INT NOT NULL,
  lua_chon_d INT NOT NULL,
  lua_chon_dung VARCHAR(1) NOT NULL CHECK (lua_chon_dung IN ('A','B','C','D')),
  muc_do VARCHAR(15) NOT NULL CHECK (muc_do IN ('DE','TRUNG_BINH','KHO')),
  giai_thich TEXT NOT NULL,
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('DANG_DUNG','TAM_AN')),
  ngay_tao DATETIME(3) NOT NULL,
  ngay_cap_nhat DATETIME(3) NOT NULL,
  CHECK (lua_chon_a <> lua_chon_b AND lua_chon_a <> lua_chon_c AND lua_chon_a <> lua_chon_d AND lua_chon_b <> lua_chon_c AND lua_chon_b <> lua_chon_d AND lua_chon_c <> lua_chon_d)
);

CREATE TABLE phong_choi (
  ma_phong BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_tham_gia VARCHAR(12) NOT NULL UNIQUE,
  ma_chu_phong BIGINT NOT NULL,
  FOREIGN KEY (ma_chu_phong) REFERENCES nguoi_dung(ma_nguoi_dung),
  che_do VARCHAR(20) NOT NULL CHECK (che_do IN ('CLASSIC','SPEED')),
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('CHO','DANG_DAU','DONG')),
  ngay_tao DATETIME(3) NOT NULL
);

CREATE TABLE thanh_vien_phong (
  ma_ban_ghi BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_phong BIGINT NOT NULL,
  FOREIGN KEY (ma_phong) REFERENCES phong_choi(ma_phong),
  ma_nguoi_dung BIGINT NOT NULL,
  FOREIGN KEY (ma_nguoi_dung) REFERENCES nguoi_dung(ma_nguoi_dung),
  da_san_sang BOOLEAN NOT NULL DEFAULT FALSE,
  luc_tham_gia DATETIME(3) NOT NULL,
  UNIQUE (ma_phong,ma_nguoi_dung)
);

CREATE TABLE giai_dau (
  ma_giai_dau BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_tham_gia VARCHAR(12) NOT NULL UNIQUE,
  ten_giai VARCHAR(120) NOT NULL,
  ma_nguoi_tao BIGINT NOT NULL,
  FOREIGN KEY (ma_nguoi_tao) REFERENCES nguoi_dung(ma_nguoi_dung),
  so_nguoi_toi_da INT NOT NULL CHECK (so_nguoi_toi_da IN (4,8)),
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('CHO','DANG_DAU','KET_THUC','HUY')),
  luc_tao DATETIME(3) NOT NULL,
  luc_bat_dau DATETIME(3),
  luc_ket_thuc DATETIME(3),
  ma_vo_dich BIGINT,
  FOREIGN KEY (ma_vo_dich) REFERENCES nguoi_dung(ma_nguoi_dung)
);

CREATE TABLE thanh_vien_giai_dau (
  ma_ban_ghi BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_giai_dau BIGINT NOT NULL,
  FOREIGN KEY (ma_giai_dau) REFERENCES giai_dau(ma_giai_dau),
  ma_nguoi_dung BIGINT NOT NULL,
  FOREIGN KEY (ma_nguoi_dung) REFERENCES nguoi_dung(ma_nguoi_dung),
  thu_tu_dang_ky INT NOT NULL CHECK (thu_tu_dang_ky >= 1),
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('DANG_KY','DANG_DAU','BI_LOAI','VO_DICH')),
  luc_tham_gia DATETIME(3) NOT NULL,
  UNIQUE (ma_giai_dau,ma_nguoi_dung),
  UNIQUE (ma_giai_dau,thu_tu_dang_ky)
);

CREATE TABLE cap_dau_giai (
  ma_cap_dau BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_giai_dau BIGINT NOT NULL,
  FOREIGN KEY (ma_giai_dau) REFERENCES giai_dau(ma_giai_dau),
  so_vong INT NOT NULL CHECK (so_vong >= 1),
  thu_tu_cap INT NOT NULL CHECK (thu_tu_cap >= 1),
  ma_nguoi_1 BIGINT,
  FOREIGN KEY (ma_nguoi_1) REFERENCES nguoi_dung(ma_nguoi_dung),
  ma_nguoi_2 BIGINT,
  FOREIGN KEY (ma_nguoi_2) REFERENCES nguoi_dung(ma_nguoi_dung),
  ma_nguoi_thang BIGINT,
  FOREIGN KEY (ma_nguoi_thang) REFERENCES nguoi_dung(ma_nguoi_dung),
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('CHO','DANG_DAU','CHO_DAU_LAI','HOAN_THANH')),
  UNIQUE (ma_giai_dau,so_vong,thu_tu_cap),
  CHECK (ma_nguoi_1 IS NULL OR ma_nguoi_2 IS NULL OR ma_nguoi_1 <> ma_nguoi_2)
);

CREATE TABLE tran_dau (
  ma_tran_dau BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_phong BIGINT,
  FOREIGN KEY (ma_phong) REFERENCES phong_choi(ma_phong),
  ma_cap_dau BIGINT,
  FOREIGN KEY (ma_cap_dau) REFERENCES cap_dau_giai(ma_cap_dau),
  lan_thu INT NOT NULL CHECK (lan_thu >= 1),
  che_do VARCHAR(20) NOT NULL CHECK (che_do IN ('CLASSIC','SPEED')),
  loai_tran VARCHAR(20) NOT NULL CHECK (loai_tran IN ('THUONG','XEP_HANG','GIAI_DAU')),
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('CHO','DANG_DAU','KET_THUC','HUY','GIAN_DOAN')),
  cau_hinh_luat JSON NOT NULL,
  ngay_tao DATETIME(3) NOT NULL,
  luc_bat_dau DATETIME(3),
  luc_het_han DATETIME(3),
  luc_ket_thuc DATETIME(3),
  ma_nguoi_thang BIGINT,
  FOREIGN KEY (ma_nguoi_thang) REFERENCES nguoi_dung(ma_nguoi_dung),
  ly_do_ket_thuc VARCHAR(40),
  UNIQUE (ma_cap_dau,lan_thu),
  CHECK (loai_tran = 'THUONG' OR che_do = 'CLASSIC'),
  CHECK ((loai_tran = 'GIAI_DAU' AND ma_cap_dau IS NOT NULL) OR (loai_tran <> 'GIAI_DAU' AND ma_cap_dau IS NULL))
);

CREATE TABLE nguoi_choi_tran (
  ma_ban_ghi BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_tran_dau BIGINT NOT NULL,
  FOREIGN KEY (ma_tran_dau) REFERENCES tran_dau(ma_tran_dau),
  ma_nguoi_dung BIGINT NOT NULL,
  FOREIGN KEY (ma_nguoi_dung) REFERENCES nguoi_dung(ma_nguoi_dung),
  vi_tri INT NOT NULL CHECK (vi_tri IN (1,2)),
  so_diem INT NOT NULL DEFAULT 0,
  so_cau_dung INT NOT NULL DEFAULT 0,
  tong_thoi_gian_dung_ns BIGINT NOT NULL DEFAULT 0 CHECK (tong_thoi_gian_dung_ns >= 0),
  ket_qua VARCHAR(20),
  diem_xep_hang_truoc INT,
  diem_xep_hang_sau INT,
  luc_mat_ket_noi DATETIME(3),
  UNIQUE (ma_tran_dau,ma_nguoi_dung),
  UNIQUE (ma_tran_dau,vi_tri),
  CHECK (so_cau_dung >= 0)
);

CREATE TABLE cau_hoi_tran (
  ma_cau_hoi_tran BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_tran_dau BIGINT NOT NULL,
  FOREIGN KEY (ma_tran_dau) REFERENCES tran_dau(ma_tran_dau),
  ma_cau_hoi BIGINT NOT NULL,
  FOREIGN KEY (ma_cau_hoi) REFERENCES cau_hoi(ma_cau_hoi),
  thu_tu INT NOT NULL CHECK (thu_tu >= 1),
  loai_cau VARCHAR(15) NOT NULL CHECK (loai_cau IN ('CHINH','PHU')),
  noi_dung TEXT NOT NULL,
  lua_chon_a INT NOT NULL,
  lua_chon_b INT NOT NULL,
  lua_chon_c INT NOT NULL,
  lua_chon_d INT NOT NULL,
  lua_chon_dung VARCHAR(1) NOT NULL CHECK (lua_chon_dung IN ('A','B','C','D')),
  muc_do VARCHAR(15) NOT NULL,
  giai_thich TEXT NOT NULL,
  UNIQUE (ma_tran_dau,thu_tu)
);

CREATE TABLE luot_cau_hoi (
  ma_luot BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_cau_hoi_tran BIGINT NOT NULL,
  FOREIGN KEY (ma_cau_hoi_tran) REFERENCES cau_hoi_tran(ma_cau_hoi_tran),
  ma_nguoi_dung BIGINT NOT NULL,
  FOREIGN KEY (ma_nguoi_dung) REFERENCES nguoi_dung(ma_nguoi_dung),
  luc_phat DATETIME(3) NOT NULL,
  luc_het_han DATETIME(3) NOT NULL,
  luc_tra_loi DATETIME(3),
  thoi_gian_tra_loi_ns BIGINT,
  lua_chon_da_gui VARCHAR(1),
  dung_sai BOOLEAN,
  diem_thay_doi INT NOT NULL DEFAULT 0,
  trang_thai VARCHAR(20) NOT NULL CHECK (trang_thai IN ('DANG_MO','DA_TRA_LOI','HET_GIO','DONG')),
  da_cham_diem BOOLEAN NOT NULL DEFAULT FALSE,
  UNIQUE (ma_cau_hoi_tran,ma_nguoi_dung),
  CHECK (luc_het_han >= luc_phat),
  CHECK (lua_chon_da_gui IS NULL OR lua_chon_da_gui IN ('A','B','C','D'))
);

CREATE TABLE lich_su_xep_hang (
  ma_ban_ghi BIGINT AUTO_INCREMENT PRIMARY KEY,
  ma_tran_dau BIGINT NOT NULL,
  FOREIGN KEY (ma_tran_dau) REFERENCES tran_dau(ma_tran_dau),
  ma_nguoi_dung BIGINT NOT NULL,
  FOREIGN KEY (ma_nguoi_dung) REFERENCES nguoi_dung(ma_nguoi_dung),
  diem_truoc INT NOT NULL,
  diem_thay_doi INT NOT NULL,
  diem_sau INT NOT NULL,
  luc_cap_nhat DATETIME(3) NOT NULL,
  UNIQUE (ma_tran_dau,ma_nguoi_dung),
  CHECK (diem_sau = diem_truoc + diem_thay_doi)
);

CREATE INDEX ix_user_rating ON nguoi_dung(diem_xep_hang,ma_nguoi_dung);

CREATE INDEX ix_player_history ON nguoi_choi_tran(ma_nguoi_dung,ma_tran_dau);

CREATE INDEX ix_match_status ON tran_dau(trang_thai,ngay_tao);

CREATE INDEX ix_question_status ON cau_hoi(trang_thai,muc_do);
