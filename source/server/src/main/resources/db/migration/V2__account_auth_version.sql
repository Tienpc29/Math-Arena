-- Incremented on password change to revoke JWTs and WebSocket tickets already issued.
ALTER TABLE nguoi_dung ADD COLUMN phien_xac_thuc INT NOT NULL DEFAULT 0;
