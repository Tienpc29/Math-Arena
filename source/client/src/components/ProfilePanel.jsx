import { useEffect, useRef, useState } from 'react';
import { AtSign, Camera, ImagePlus, KeyRound, LoaderCircle, Mail, Upload, UserRound, X } from 'lucide-react';
import { Avatar, Button, PageTitle } from './Common';

export default function ProfilePanel({ state, request, notify, refreshState, onPasswordChanged }) {
  const user = state.user;
  const [file, setFile] = useState(null), [preview, setPreview] = useState(''), [pending, setPending] = useState('');
  const [passwordOpen, setPasswordOpen] = useState(false);
  const [passwordError, setPasswordError] = useState('');
  const fileInput = useRef(null), passwordDialog = useRef(null);
  useEffect(() => {
    if (!file) { setPreview(''); return; }
    const url = URL.createObjectURL(file); setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);
  useEffect(() => {
    if (!passwordOpen) return;
    const dialog = passwordDialog.current;
    const previousOverflow = document.body.style.overflow;
    dialog.showModal(); dialog.querySelector('input')?.focus(); document.body.style.overflow = 'hidden';
    return () => { if (dialog.open) dialog.close(); document.body.style.overflow = previousOverflow; };
  }, [passwordOpen]);
  async function run(kind, operation) {
    setPending(kind);
    try { await operation(); } catch (error) { if (kind === 'password') setPasswordError(error.message); else notify(error.message); } finally { setPending(''); }
  }
  function selectFile(event) {
    const next = event.target.files?.[0];
    if (!next) { setFile(null); return; }
    if (!['image/png', 'image/jpeg'].includes(next.type) || next.size > 2 * 1024 * 1024) {
      event.target.value = ''; setFile(null); notify('Chọn ảnh PNG hoặc JPEG không quá 2 MB.'); return;
    }
    setFile(next);
  }
  function clearFile() {
    setFile(null); if (fileInput.current) fileInput.current.value = '';
  }
  async function saveAvatar(event) {
    event.preventDefault();
    if (!file) return;
    await run('avatar', async () => {
      const body = new FormData(); body.append('file', file);
      await request('/me/avatar', { method: 'POST', body });
      await refreshState(); setFile(null); if (fileInput.current) fileInput.current.value = '';
    });
  }
  async function savePassword(event) {
    event.preventDefault(); const body = Object.fromEntries(new FormData(event.currentTarget));
    setPasswordError('');
    if (body.newPassword !== body.confirmPassword) { setPasswordError('Xác nhận mật khẩu mới không khớp.'); return; }
    await run('password', async () => {
      await request('/me/password', { method: 'POST', body });
      onPasswordChanged();
    });
  }
  return <>
    <PageTitle title="Hồ sơ của bạn." />
    <section className="profile-panel profile-card" aria-label="Hồ sơ tài khoản">
      <div className="profile-identity">
        <div className="profile-avatar-wrap">
          <Avatar user={{ ...user, avatar: preview || user.avatar }} large />
          <button className="profile-camera" type="button" onClick={() => fileInput.current?.click()} aria-label="Thay ảnh đại diện" disabled={!!pending}><Camera size={17} /></button>
        </div>
        <div className="profile-avatar-description"><h2>Ảnh đại diện</h2><p>Để mọi người nhận ra bạn.</p></div>
        <form className="avatar-form" onSubmit={saveAvatar}>
          <input className="profile-file-input" ref={fileInput} name="avatarFile" aria-label="Chọn ảnh đại diện" type="file" accept="image/png,image/jpeg" onChange={selectFile} disabled={!!pending} />
          <Button secondary type="button" onClick={() => fileInput.current?.click()} disabled={!!pending}><ImagePlus size={17} />Chọn ảnh mới</Button>
          <p className="profile-upload-hint">PNG hoặc JPEG · Tối đa 2 MB<br />Kích thước tối đa 4096 × 4096 px</p>
          {file && <div className="profile-upload-selection">
            <div className="profile-file-name"><span title={file.name}>{file.name}</span><button type="button" className="icon-button" aria-label="Hủy ảnh đã chọn" onClick={clearFile} disabled={!!pending}><X size={16} /></button></div>
            <Button disabled={!!pending}>{pending === 'avatar' ? <LoaderCircle size={17} className="spin" /> : <Upload size={17} />}Tải ảnh lên</Button>
          </div>}
        </form>
      </div>
      <div className="profile-fields">
        <header className="profile-section-heading"><h3>Thông tin cá nhân</h3></header>
        <dl className="profile-details">
          <div><dt><UserRound size={18} aria-hidden="true" /><span>Tên</span></dt><dd>{user.displayName}</dd></div>
          <div><dt><AtSign size={18} aria-hidden="true" /><span>Tên đăng nhập</span></dt><dd>{user.username}</dd></div>
          <div><dt><Mail size={18} aria-hidden="true" /><span>Gmail</span></dt><dd>{user.email || '—'}</dd></div>
        </dl>
        <div className="profile-security">
          <div className="profile-security-label"><KeyRound size={19} aria-hidden="true" /><div><h4>Mật khẩu</h4><p>Thay đổi mật khẩu đăng nhập.</p></div></div>
          <Button secondary className="open-password-button" onClick={() => { setPasswordError(''); setPasswordOpen(true); }} disabled={!!pending}>Đổi mật khẩu</Button>
        </div>
      </div>
    </section>
    {passwordOpen && <dialog ref={passwordDialog} className="password-dialog" aria-labelledby="change-password-title" onClose={() => setPasswordOpen(false)} onCancel={event => { if (pending) event.preventDefault(); }}>
      <div className="password-dialog-heading"><h2 id="change-password-title">Đổi mật khẩu</h2><button className="icon-button" onClick={() => setPasswordOpen(false)} disabled={!!pending} aria-label="Đóng đổi mật khẩu"><X size={20} /></button></div>
      <p className="muted">Xác nhận mật khẩu hiện tại. Sau khi đổi thành công, bạn cần đăng nhập lại.</p>
      {passwordError && <p className="error-text" role="alert">{passwordError}</p>}
      <form onSubmit={savePassword}>
        <label>Mật khẩu hiện tại<input name="currentPassword" type="password" autoComplete="current-password" autoFocus required maxLength={72} disabled={!!pending} /></label>
        <div className="option-fields"><label>Mật khẩu mới<input name="newPassword" type="password" autoComplete="new-password" required minLength={8} maxLength={72} placeholder="Tối thiểu 8 ký tự" disabled={!!pending} /></label><label>Xác nhận mật khẩu mới<input name="confirmPassword" type="password" autoComplete="new-password" required minLength={8} maxLength={72} disabled={!!pending} /></label></div>
        <div className="password-dialog-actions"><Button secondary type="button" onClick={() => setPasswordOpen(false)} disabled={!!pending}>Hủy</Button><Button disabled={!!pending}>{pending === 'password' && <LoaderCircle size={17} className="spin" />}Xác nhận đổi mật khẩu<KeyRound size={17} /></Button></div>
      </form>
    </dialog>}
  </>;
}
