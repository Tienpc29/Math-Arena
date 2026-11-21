import Tournaments from './components/TournamentsPanel';
import { useCallback, useEffect, useRef, useState } from 'react';
import { ArrowUpRight, ArrowRight, ArrowLeft, Swords, Zap, Trophy, History, LayoutGrid, LogOut, Plus, Check, X, Copy, Users, Radio, Target, Clock3, ShieldCheck, BookOpen, Search, LoaderCircle, Menu } from 'lucide-react';
import { api } from './api';
import { useArena } from './useArena';
import { Avatar, Button, Empty, Spinner, Stat, PageTitle } from './components/Common';
import ProfilePanel from './components/ProfilePanel';
import AdminPanel from './components/AdminPanel';

const navigation = [
  ['home', 'Trang chủ'], ['arena', 'Đấu trường'],
  ['tournaments', 'Giải đấu'], ['room', 'Chơi với bạn bè'], ['rankings', 'Bảng xếp hạng'],
];
const modes = { CLASSIC: 'Đối kháng', SPEED: 'Đấu tốc độ' };
const statuses = { CHO: 'Đang chờ', DANG_DAU: 'Đang thi đấu', KET_THUC: 'Đã kết thúc', HUY: 'Đã hủy', GIAN_DOAN: 'Gián đoạn', CHO_DAU_LAI: 'Chờ đấu lại', HOAN_THANH: 'Hoàn thành' };
const results = { THANG: 'Chiến thắng', THUA: 'Thất bại', HOA: 'Hòa', HUY: 'Đã hủy', GIAN_DOAN: 'Gián đoạn' };
const date = value => value ? new Date(value).toLocaleString('vi-VN', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' }) : '—';






function Auth({ onSession, notify }) {
  const [register, setRegister] = useState(false), [busy, setBusy] = useState(false);
  async function submit(event) {
    event.preventDefault(); setBusy(true);
    const values = Object.fromEntries(new FormData(event.currentTarget));
    try { onSession(await api(register ? '/auth/register' : '/auth/login', null, { method: 'POST', body: values })); }
    catch (error) { notify(error.message); } finally { setBusy(false); }
  }
  return <main className="auth-layout">
    <section className="auth-form"><div className="form-card"><div className="auth-brand"><Logo /></div><h2>{register ? 'Tạo tài khoản' : 'Đăng nhập Math Arena'}</h2>{register && <p className="muted">Tạo tài khoản và tìm đối thủ đầu tiên của bạn.</p>}<form onSubmit={submit}>
      {register && <label>Tên hiển thị<input name="displayName" placeholder="Bạn muốn được gọi là gì?" required maxLength={80} autoComplete="nickname" /></label>}
      <label>Tên đăng nhập<input name="username" placeholder="Tên đăng nhập của bạn" required minLength={register ? 3 : 1} maxLength={30} autoComplete="username" pattern={register ? '[a-z0-9_]+' : undefined} /></label>
      {register && <label>Email<input name="email" type="email" placeholder="ban@example.com" required maxLength={120} autoComplete="email" /></label>}
      <label>Mật khẩu<input name="password" type="password" placeholder={register ? 'Tối thiểu 8 ký tự' : 'Nhập mật khẩu'} required minLength={register ? 8 : 1} maxLength={72} autoComplete={register ? 'new-password' : 'current-password'} /></label>
      <Button disabled={busy}>{busy ? <LoaderCircle className="spin" size={18} /> : null}{register ? 'Tạo tài khoản' : 'Vào đấu trường'}<ArrowRight size={18} /></Button>
    </form><p className="auth-switch">{register ? 'Đã có tài khoản?' : 'Chưa có tài khoản?'} <button onClick={() => setRegister(!register)}>{register ? 'Đăng nhập' : 'Đăng ký ngay'}</button></p><div className="form-assurance"><ShieldCheck size={17} /> Điểm số và thời gian được kiểm soát bởi server.</div></div></section>
  </main>;
}
function Logo() { return <div className="logo" role="img" aria-label="Math Arena"><span className="logo-mark logo-operations" aria-hidden="true"><span>+</span><span>−</span><span>×</span><span>÷</span></span><div>MATH<span>ARENA</span></div></div>; }

export default function App() {
  const [token, setToken] = useState(() => sessionStorage.getItem('math-arena-token'));
  const [tab, setTab] = useState('home'), [toast, setToast] = useState(null), [busy, setBusy] = useState(false);
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const collapseButton = useRef(null), reopenButton = useRef(null);
  const notify = useCallback((message, tone = 'info') => setToast({ message, tone }), []);
  const { state, connection, send, offset, reconnect, refreshState, tournamentVersion } = useArena(token, notify);
  const [now, setNow] = useState(Date.now());
  useEffect(() => { const timer = setInterval(() => setNow(Date.now() + offset), 100); return () => clearInterval(timer); }, [offset]);
  useEffect(() => { if (!toast) return; const timer = setTimeout(() => setToast(null), 5000); return () => clearTimeout(timer); }, [toast]);
  const sidebarExpanded = !sidebarCollapsed;
  const toggleSidebar = () => {
    setSidebarCollapsed(collapsed => !collapsed);
    requestAnimationFrame(() => (sidebarExpanded ? reopenButton.current : collapseButton.current)?.focus({ preventScroll: true }));
  };
  const navigate = next => setTab(next);
  const request = useCallback((path, options) => api(path, token, options), [token]);
  async function action(callback) { setBusy(true); try { return await callback(); } catch (error) { notify(error.message); } finally { setBusy(false); } }
  function session(data) { sessionStorage.setItem('math-arena-token', data.token); setToken(data.token); }
  function logout() { sessionStorage.removeItem('math-arena-token'); setToken(null); setTab('home'); }
  const user = state?.user;
  const isAdmin = user?.role === 'ADMIN';
  const currentTab = isAdmin && !['rankings', 'admin', 'profile'].includes(tab) ? 'admin' : tab;
  const visibleNavigation = !user ? [] : isAdmin ? [['rankings', 'Bảng xếp hạng', Trophy], ['admin', 'Quản trị', ShieldCheck]] : navigation;
  const toastView = toast && <div className={`toast toast-${toast.tone}`} role="status">{toast.tone === 'success' ? <Check size={18} /> : toast.tone === 'error' ? <X size={18} /> : <Radio size={18} />}<span>{toast.message}</span><button onClick={() => setToast(null)} aria-label="Đóng thông báo"><X size={16} /></button></div>;
  if (!token) return <><Auth onSession={session} notify={notify} />{toastView}</>;
  return <div className={`app-shell${sidebarCollapsed ? ' sidebar-collapsed' : ''}`}>
    <aside id="main-navigation" className="sidebar" inert={!sidebarExpanded} aria-hidden={!sidebarExpanded}>
      <div className="sidebar-brand-row">
        <Logo />
        <button ref={collapseButton} className="sidebar-collapse" onClick={toggleSidebar} aria-label="Đóng menu" title="Thu gọn thanh điều hướng" aria-expanded={sidebarExpanded} aria-controls="main-navigation"><ArrowLeft size={18} /></button>
      </div>
      {isAdmin && <div className="sidebar-label">QUẢN LÝ HỆ THỐNG</div>}
      <nav aria-label="Điều hướng chính">{visibleNavigation.map(([id, label]) => <button key={id} className={currentTab === id ? 'selected' : ''} onClick={() => navigate(id)}>{label}{currentTab === id && <span className="nav-dot" />}</button>)}</nav>
      <div className="sidebar-account">
        <button className="sidebar-profile" onClick={() => navigate('profile')} aria-label="Mở hồ sơ tài khoản" aria-current={currentTab === 'profile' ? 'page' : undefined}>
          <Avatar user={user} />
          <span className="sidebar-profile-details"><strong title={user?.displayName}>{user?.displayName || 'Người chơi'}</strong><small>{isAdmin ? 'QUẢN TRỊ VIÊN' : `${user?.rating ?? '—'} ELO`}</small></span>
        </button>
        <button className="icon-button sidebar-logout" onClick={logout} title="Đăng xuất" aria-label="Đăng xuất"><LogOut size={18} /></button>
      </div>
    </aside>
    {!sidebarExpanded && <button ref={reopenButton} className="sidebar-toggle" onClick={toggleSidebar} aria-label="Mở menu" title="Mở thanh điều hướng" aria-expanded={false} aria-controls="main-navigation"><Menu size={20} /></button>}
    <div className="main-shell">
      <main className="workspace">
        {connection !== 'online' && <div className="network-banner"><Radio size={18} /><span>{connection === 'replaced' ? 'Tab khác đang điều khiển tài khoản này.' : connection === 'expired' ? 'Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.' : 'Đang khôi phục kết nối. Đồng hồ trận vẫn chạy; thời hạn quay lại là 15 giây.'}</span><button onClick={connection === 'expired' ? logout : reconnect}>{connection === 'expired' ? 'Đăng nhập' : 'Kết nối'}</button></div>}
        {!state ? <Spinner /> : !isAdmin && state.game ? <Battle game={state.game} user={user} now={now} send={send} connected={connection === 'online'} /> : !isAdmin && state.result ? <Result result={state.result} user={user} send={send} /> : <>
          {currentTab === 'home' && <Home state={state} request={request} />}
          {currentTab === 'arena' && <ArenaLobby state={state} send={send} navigate={navigate} connected={connection === 'online'} />}
          {currentTab === 'room' && (state.room ? <Room state={state} request={request} action={action} send={send} navigate={navigate} busy={busy} user={user} connected={connection === 'online'} /> : <RoomFinder request={request} action={action} busy={busy} connected={connection === 'online'} queued={!!state.queue} />)}
          {currentTab === 'rankings' && <Rankings request={request} user={user} />}
          {currentTab === 'tournaments' && <Tournaments request={request} user={user} action={action} busy={busy} version={tournamentVersion} />}
          {currentTab === 'profile' && <ProfilePanel state={state} request={request} notify={notify} refreshState={refreshState} onPasswordChanged={logout} />}
          {currentTab === 'admin' && isAdmin && <AdminPanel request={request} action={action} busy={busy} user={user} />}
        </>}
      </main>
    </div>
    {!isAdmin && state?.queue && !state.game && <QueueModal queue={state.queue} now={now} send={send} />}
    {toastView}
  </div>;
}

function Home({ state, request }) {
  const user = state.user, stats = state.stats;
  return <>
    <section className="hero hero-compact"><div className="hero-content"><h1 className="hero-greeting">Xin chào, {user.displayName}</h1><h2 className="hero-slogan">Đấu bằng trí, thắng bằng tốc độ.</h2></div><div className="hero-art" aria-hidden="true"><div className="orbit orbit-one" /><div className="orbit orbit-two" /><div className="math-tile tile-one">×</div><div className="math-tile tile-two">÷</div><div className="math-tile tile-three">+</div><div className="hero-equation">x² <span>+</span> y²</div><span className="spark spark-one">✳</span><span className="spark spark-two">✧</span></div></section>
    <div className="stat-grid dashboard-stats"><Stat label="ĐIỂM XẾP HẠNG" value={user.rating} suffix="Elo" icon={Trophy} /><Stat label="TRẬN ĐÃ HOÀN THÀNH" value={stats.matches} icon={Swords} /><Stat label="TỶ LỆ CHIẾN THẮNG" value={stats.matches ? Math.round(stats.wins / stats.matches * 100) : 0} suffix="%" icon={Target} /></div>
    <section className="dashboard-history"><MatchHistory request={request} user={user} /></section>
  </>;
}

function QueueModal({ queue, now, send }) {
  const ranked = queue.type === 'XEP_HANG';
  const seconds = Math.max(0, Math.floor((now - queue.since) / 1000));
  return <div className="modal-backdrop"><section className="queue-modal" role="dialog" aria-modal="true" aria-labelledby="queue-title">
    <div className="radar"><LoaderCircle className="spin" size={32} /></div>
    <span className="eyebrow">{modes[queue.mode]}{ranked ? ' · Xếp hạng' : ''}</span>
    <h2 id="queue-title">Đang tìm đối thủ{ranked ? ' xứng tầm' : ' ngẫu nhiên'}.</h2>
    <p className="muted">{ranked ? `Ưu tiên người chơi cùng chế độ, gần mức ${queue.rating} Elo. Kết quả trận được tính Elo.` : 'Ghép với người đang chờ cùng chế độ.'}</p>
    <div className="queue-timer">{seconds}<small>giây</small></div>
    {ranked && <p className="muted">Phạm vi hiện tại: ±{Math.min(400, 100 + Math.floor(seconds / 10) * 50)} Elo</p>}
    <p className="muted">Trận tự bắt đầu khi tìm được đối thủ.</p>
    <Button secondary onClick={() => send('HUY_TIM_TRAN')}>Hủy tìm trận</Button>
  </section></div>;
}

function ArenaLobby({ state, send, navigate, connected }) {
  const [helpMode, setHelpMode] = useState(null);
  return <>
    <PageTitle title="Đấu trường" />
    <div className="arena-matchmaking-grid">
      {Object.entries(modes).map(([mode, label]) => <section key={mode} className="matchmaking-panel" aria-labelledby={`mode-${mode}`}>
        <div className="matchmaking-heading"><h2 id={`mode-${mode}`}>{label}</h2><button className="mode-help" onClick={() => setHelpMode(mode)} aria-label={`Cách chơi và luật ${label}`} aria-haspopup="dialog">?</button></div>
        <p>Ghép ngẫu nhiên với người chơi cùng chế độ, ưu tiên Elo gần nhau. Kết quả trận được tính Elo.</p>
        <Button onClick={() => send('TIM_TRAN_NGAU_NHIEN', { mode })} disabled={!connected || !!state.room || !!state.queue}>Tìm trận</Button>
      </section>)}
    </div>
    {state.room && <p className="arena-room-notice">Bạn đang ở phòng {state.room.code}. <button className="text-button" onClick={() => navigate('room')}>Về phòng để rời phòng</button></p>}
    <button className="text-button private-room-link" onClick={() => navigate('room')}>Chơi với bạn bè bằng phòng riêng<ArrowRight size={16} /></button>
    {helpMode && <ModeHelp mode={helpMode} onClose={() => setHelpMode(null)} />}
  </>;
}

function RoomFinder({ request, action, busy, connected, queued }) {
  const [code, setCode] = useState('');
  const disabled = busy || !connected || queued;
  return <><PageTitle title="Chơi với bạn bè" />
    <div className="room-finder-grid">
      <section className="join-panel"><h3>Nhập mã phòng</h3><p className="muted">Tham gia phòng riêng bằng mã bạn bè chia sẻ.</p>
        <form className="inline-form" onSubmit={event => { event.preventDefault(); action(() => request('/rooms/join', { method: 'POST', body: { code } })); }}>
          <input aria-label="Mã phòng" placeholder="Nhập mã phòng" value={code} onChange={event => setCode(event.target.value.toUpperCase())} required maxLength={12} />
          <Button disabled={disabled}>Tham gia<ArrowRight size={17} /></Button>
        </form>
      </section>
      <section className="join-panel"><h3>Tạo phòng riêng</h3><p className="muted">Chọn chế độ, sau đó gửi mã phòng cho bạn bè.</p>
        <div className="private-room-buttons">{Object.entries(modes).map(([mode, label]) => <Button key={mode} secondary disabled={disabled} onClick={() => action(() => request('/rooms', { method: 'POST', body: { mode } }))}>{label}<Plus size={16} /></Button>)}</div>
      </section>
    </div>
  </>;
}

function ModeHelp({ mode, onClose }) {
  const dialogRef = useRef(null);
  useEffect(() => {
    const dialog = dialogRef.current;
    const previousOverflow = document.body.style.overflow;
    dialog.showModal();
    document.body.style.overflow = 'hidden';
    return () => {
      if (dialog.open) dialog.close();
      document.body.style.overflow = previousOverflow;
    };
  }, []);
  // Effect cleanup closes the native dialog during StrictMode replay as well as unmount.
  // Only explicit user actions should dismiss the React component.
  return <dialog ref={dialogRef} className="mode-help-dialog" aria-labelledby="mode-help-title" aria-describedby="mode-help-intro" onCancel={event => { event.preventDefault(); onClose(); }}>
    <div className="mode-help-heading"><h2 id="mode-help-title">{modes[mode]}</h2><button className="icon-button" onClick={onClose} aria-label="Đóng thông tin"><X size={20} /></button></div>
    <p id="mode-help-intro" className="mode-help-intro">{mode === 'CLASSIC'
      ? 'So tài trực tiếp với một đối thủ qua từng câu hỏi. Hãy trả lời chính xác và nhanh hơn để giành lợi thế.'
      : 'Thử thách giải toán liên tục trong 2 phút. Tự làm chủ nhịp độ và tích lũy điểm trước khi đồng hồ kết thúc.'}</p>
    <section className="mode-help-section" aria-labelledby="mode-help-how">
      <h3 id="mode-help-how">Cách chơi</h3>
      <ol>
        <li>Bấm “Tìm trận” để ghép ngẫu nhiên với người đang chờ cùng chế độ. Trận tự bắt đầu khi tìm được đối thủ; bạn có thể hủy khi đang chờ.</li>
        <li>Vào “Chơi với bạn bè” để tạo phòng hoặc nhập mã. Trong phòng riêng, cả hai bấm “Tôi đã sẵn sàng”, sau đó chủ phòng bấm “Bắt đầu trận”.</li>
        <li>Chọn đáp án bằng chuột hoặc nhấn A / B / C / D hay 1 / 2 / 3 / 4. Mỗi câu chỉ được trả lời một lần, không thể đổi đáp án.</li>
        <li>{mode === 'CLASSIC' ? 'Chờ cả hai trả lời hoặc hết giờ để xem đáp án, sau đó cùng chuyển sang câu tiếp theo.' : 'Trả lời liên tục theo tiến độ của bạn; không cần chờ đối thủ. Theo dõi thời gian còn lại và điểm số của hai người.'}</li>
      </ol>
    </section>
    <section className="mode-help-section" aria-labelledby="mode-help-rules">
      <h3 id="mode-help-rules">Luật chơi và tính điểm</h3>
      {mode === 'CLASSIC' ? <ul>
        <li>Trận gồm <strong>10 câu hỏi</strong>, tối đa <strong>20 giây mỗi câu</strong>. Hai người nhận cùng câu hỏi vào cùng thời điểm.</li>
        <li>Trả lời đúng <strong>+10 điểm</strong>; sai hoặc hết giờ <strong>0 điểm</strong>.</li>
        <li>Chỉ khi cả hai trả lời đúng, người nhanh hơn <strong>trên 50 mili giây</strong> được thưởng thêm <strong>5 điểm</strong>. Chênh lệch từ 50 mili giây trở xuống không có điểm thưởng.</li>
        <li>Người có tổng điểm cao hơn thắng; bằng điểm thì hòa. Ghép ngẫu nhiên được tính Elo; phòng riêng và giải đấu không tính Elo.</li>
      </ul> : <ul>
        <li>Trận kéo dài <strong>120 giây</strong>. Hai người dùng cùng bộ câu hỏi và thứ tự, nhưng mỗi người có tiến độ riêng.</li>
        <li>Mỗi câu tối đa <strong>15 giây</strong>, không vượt quá thời gian còn lại của trận.</li>
        <li>Trả lời đúng <strong>+10 điểm</strong> và chuyển câu ngay. Trả lời sai <strong>−5 điểm</strong>, chờ <strong>3 giây</strong> trước câu tiếp theo. Hết giờ câu được <strong>0 điểm</strong> và chuyển câu.</li>
        <li>Hết 120 giây, người có điểm cao hơn thắng. Nếu bằng điểm, người có tổng thời gian trả lời đúng thấp hơn thắng; vẫn bằng nhau thì hòa. Ghép ngẫu nhiên được tính Elo; phòng riêng không tính Elo.</li>
      </ul>}
      <p className="mode-help-footnote">Hai chế độ dùng chung điểm Elo và bảng xếp hạng. Bấm “Bỏ cuộc” sẽ bị xử thua và vẫn tính Elo nếu là trận ghép ngẫu nhiên. Trận hủy hoặc gián đoạn không thay đổi Elo.</p>
    </section>
    <Button onClick={onClose}>Đã hiểu</Button>
  </dialog>;
}


function Room({ state, request, action, send, navigate, busy, user, connected }) {
  const room = state.room;
  if (!room) return <><PageTitle eyebrow="PHÒNG RIÊNG" title="Chơi cùng bạn bè." description="Tạo phòng hoặc nhập mã từ trang đấu trường." /><Button onClick={() => navigate('home')}>Về đấu trường<ArrowRight size={17} /></Button></>;
  const self = room.players.find(p => p.user.id === user.id);
  const ready = room.players.length === 2 && room.players.every(p => p.ready);
  return <><PageTitle title={modes[room.mode]} /><section className="room-panel"><div className="room-code"><span className="eyebrow">MÃ PHÒNG</span><button title="Sao chép mã phòng" onClick={() => action(async () => { await navigator.clipboard.writeText(room.code); })}>{room.code}<Copy size={20} /></button><p className="muted">Gửi mã này cho người bạn muốn thách đấu.</p></div><div className="room-players">{[0, 1].map(index => { const p = room.players[index]; return p ? <article key={p.user.id}><Avatar user={p.user} large /><h3>{p.user.displayName}</h3><p className="muted">{p.user.rating} Elo · {p.user.id === room.ownerId ? 'Chủ phòng' : 'Người thách đấu'}</p><span className={`ready-badge ${p.ready ? 'ready' : ''}`}>{p.ready ? <Check size={15} /> : <Clock3 size={15} />}{p.ready ? 'Đã sẵn sàng' : 'Chưa sẵn sàng'}</span></article> : <article key="waiting" className="waiting-player"><div className="empty-avatar"><Users size={30} /></div><h3>Chờ đối thủ…</h3><p className="muted">Chia sẻ mã để mời một người bạn.</p></article>; })}</div><div className="room-buttons"><Button secondary onClick={() => action(async () => { await request('/rooms/leave', { method: 'POST' }); navigate('home'); })} disabled={busy}>Rời phòng</Button><Button secondary={self?.ready} onClick={() => send('SAN_SANG', { ready: !self?.ready })} disabled={!connected}>{self?.ready ? 'Hủy sẵn sàng' : 'Tôi đã sẵn sàng'}<Check size={18} /></Button>{room.ownerId === user.id && <Button disabled={!ready || !connected} onClick={() => send('BAT_DAU_TRAN')}>Bắt đầu trận<Swords size={18} /></Button>}</div></section><div className="rules-note"><ShieldCheck size={20} /><p>{room.mode === 'CLASSIC' ? 'Đúng +10. Thưởng +5 chỉ khi cả hai đúng và bạn nhanh hơn trên 50 ms. Mỗi câu chỉ nhận một đáp án.' : 'Đúng +10, chuyển ngay. Sai −5, chờ 3 giây. Cùng bộ đề và thứ tự; mỗi người tiến độ riêng.'}</p></div></>;
}



function Battle({ game, user, now, send, connected }) {
  const [pending, setPending] = useState(null);
  const question = game.question;
  const scorePlayers = [...game.players].sort((a, b) => Number(b.user.id === user.id) - Number(a.user.id === user.id));
  useEffect(() => setPending(null), [question?.matchQuestionId]);
  const locked = !connected || pending || question?.submitted || game.phase !== 'QUESTION';
  const choose = useCallback(option => { if (!locked && question && send('GUI_DAP_AN', { matchId: game.id, matchQuestionId: question.matchQuestionId, optionId: option })) setPending(option); }, [locked, question, send, game.id]);
  useEffect(() => { const handler = event => { if (event.repeat || /INPUT|TEXTAREA/.test(event.target.tagName)) return; const key = event.key.toUpperCase(); const option = '1234'.includes(key) ? 'ABCD'[Number(key) - 1] : 'ABCD'.includes(key) && key.length === 1 ? key : null; if (option) choose(option); }; window.addEventListener('keydown', handler); return () => window.removeEventListener('keydown', handler); }, [choose]);
  const remaining = Math.max(0, ((game.mode === 'SPEED' ? game.deadline : question?.deadline) - now) / 1000);
  const penalty = Math.max(0, Math.ceil(((game.penaltyUntil || 0) - now) / 1000));
  const selected = question?.submitted || pending;
  return <><div className="battle-heading"><h1 className="battle-title">{modes[game.mode]} - {game.type === 'XEP_HANG' ? 'Xếp hạng' : game.type === 'GIAI_DAU' ? 'Giải đấu' : 'Phòng riêng'}</h1><button className="text-button" onClick={() => { if (confirm('Bỏ cuộc sẽ xử bạn thua trận. Bạn muốn tiếp tục?')) send('BO_CUOC'); }}>Bỏ cuộc</button></div><div className="scoreboard">{scorePlayers.map((p, i) => <section key={p.user.id} className={`player-score ${p.user.id === user.id ? 'self' : ''}`}><Avatar user={p.user} /><div><strong>{p.user.displayName}{p.user.id === user.id && <small> BẠN</small>}</strong><span>{p.online ? `${p.correct} câu đúng` : 'Mất kết nối · chờ quay lại'}</span></div><b>{p.score}</b>{i === 0 && <span className="versus">VS</span>}</section>)}</div><section className="battle-board"><div className="question-top"><span className="tag">{modes[game.mode]}</span><span>{game.mode === 'CLASSIC' ? game.round > 10 ? `CÂU PHỤ ${game.round - 10} / 5` : `CÂU ${game.round} / 10` : `CÂU ${(question?.order || game.players.find(p => p.user.id === user.id)?.progress || 0)}`}</span><span className={`time-left ${remaining < 5 ? 'urgent' : ''}`}><Clock3 size={17} />{Number.isFinite(remaining) ? Math.ceil(remaining) : '—'}<small>giây</small></span></div>{game.mode === 'SPEED' && <div className="time-progress"><span style={{ width: `${Math.max(0, Math.min(100, remaining / 120 * 100))}%` }} /></div>}
      {game.phase === 'WAIT_RECONNECT' ? <Empty icon={Radio}>Thời gian thi đấu đã kết thúc. Đang chờ xác định kết quả theo thời hạn kết nối lại.</Empty> : penalty ? <div className="penalty-state"><Clock3 size={36} /><h2>Lấy lại nhịp độ.</h2><p>Đáp án chưa chính xác. Câu mới sau <b>{penalty}</b> giây.</p></div> : question ? <><p className="question-label">TÌM ĐÁP ÁN CHÍNH XÁC</p><h2 className="math-question">{question.content}</h2><div className="answer-grid">{question.options.map((option, index) => { const letter = 'ABCD'[index], reveal = game.reveal?.correctOption; return <button key={letter} className={`answer ${selected === letter ? 'chosen' : ''} ${reveal === letter ? 'correct' : ''} ${reveal && selected === letter && reveal !== letter ? 'incorrect' : ''}`} disabled={!!locked} onClick={() => choose(letter)}><span>{letter}</span><strong>{option}</strong>{reveal === letter ? <Check size={23} /> : selected === letter ? <span className="answer-mark">●</span> : null}</button>; })}</div>{game.reveal ? <div className="round-result"><Check size={20} /><div><strong>Đáp án {game.reveal.correctOption}</strong><p>{game.reveal.explanation}</p><small>Câu tiếp theo hoặc kết quả trận sẽ xuất hiện sau ít giây.</small></div></div> : <p className="answer-hint">{selected ? 'Đã gửi đáp án. Chờ đối thủ hoặc câu tiếp theo.' : 'Nhấn A / B / C / D hoặc 1 / 2 / 3 / 4 để chọn. Mỗi câu chỉ được trả lời một lần.'}</p>}</> : <Spinner />}</section><div className="rules-note"><ShieldCheck size={19} /><p>Thời gian, điểm số và kết quả được xác định tại server. {game.mode === 'CLASSIC' ? 'Đúng +10 · Thưởng tốc độ +5 nếu đủ điều kiện.' : 'Đúng +10 · Sai −5 và nghỉ 3 giây.'}</p></div></>;
}

function Result({ result, user, send }) {
  const self = result.players.find(p => p.user.id === user.id);
  const scorePlayers = [...result.players].sort((a, b) => Number(b.user.id === user.id) - Number(a.user.id === user.id));
  return <><div className="result-heading"><PageTitle title={`${modes[result.mode]} - ${results[self?.result] || statuses[result.status]}`} description={result.reason === 'HOA_DAU_LAI' ? 'Chưa phân định được người thắng. Cặp đấu sẽ được tổ chức lại.' : result.reason === 'BO_CUOC' ? 'Trận kết thúc do bỏ cuộc hoặc hết thời hạn kết nối lại.' : result.status === 'HUY' || result.status === 'GIAN_DOAN' ? 'Trận này không tính thắng thua và không thay đổi Rating.' : undefined} /></div><section className="result-panel"><div className="result-scores">{scorePlayers.map(p => <article key={p.user.id}><Avatar user={p.user} large /><h3>{p.user.displayName}</h3><b>{p.score}</b>{p.ratingAfter != null && <strong className="rating-change">{p.ratingAfter} Elo ({p.ratingAfter - p.ratingBefore >= 0 ? '+' : ''}{p.ratingAfter - p.ratingBefore})</strong>}</article>)}</div><Button onClick={() => send('CLEAR_RESULT')}>Tiếp tục hành trình<ArrowRight size={18} /></Button></section><section className="review-section"><h2>Cùng xem lại lời giải.</h2>{result.questions?.map(q => <details key={q.matchQuestionId}><summary><span>Câu {q.order} · {q.content}</span><b>Đáp án {q.correctOption}</b></summary><p>{q.options.map((v, i) => `${'ABCD'[i]}. ${v}`).join('     ')}</p><p>{q.explanation}</p><div className="attempt-tags">{q.attempts.map(a => <span key={a.userId}>{result.players.find(p => p.user.id === a.userId)?.user.displayName}: {a.option || 'Không trả lời'} · {a.points > 0 ? '+' : ''}{a.points} điểm</span>)}</div></details>)}</section></>;
}

function Rankings({ request, user }) {
  const [rows, setRows] = useState(null), [error, setError] = useState('');
  useEffect(() => { let live = true; request('/rankings').then(r => live && setRows(r)).catch(e => live && setError(e.message)); return () => { live = false; }; }, [request]);
  return <><PageTitle title="Bảng xếp hạng" />{error ? <Empty>{error}</Empty> : !rows ? <Spinner /> : <section className="table-panel public-data-table"><div className="table-title"><h3>Bảng xếp hạng</h3><span className="tag ranking-limit">TOP 50</span></div><div className="table-scroll"><table><thead><tr><th>Hạng</th><th>Người chơi</th><th>Điểm xếp hạng</th><th>Danh hiệu</th></tr></thead><tbody>{rows.map((p, index) => <tr key={p.id} className={p.id === user.id ? 'highlight-row' : ''}><td><span className="rank-number">{String(index + 1).padStart(2, '0')}</span></td><td><div className="table-player"><Avatar user={p} /><strong>{p.displayName}</strong>{p.id === user.id && <span className="tag">BẠN</span>}</div></td><td><b>{p.rating}</b> <span className="muted">Elo</span></td><td>{p.rating >= 1400 ? 'Bậc thầy' : p.rating >= 1100 ? 'Thách đấu' : 'Nhà khám phá'}</td></tr>)}</tbody></table></div>{!rows.length && <Empty>Chưa có người chơi trên bảng xếp hạng.</Empty>}</section>}</>;
}

function MatchHistory({ request, user }) {
  const [rows, setRows] = useState(null), [detail, setDetail] = useState(null), [error, setError] = useState('');
  useEffect(() => { let live = true; request('/matches').then(r => live && setRows(r)).catch(e => live && setError(e.message)); return () => { live = false; }; }, [request]);
  if (detail) return <><button className="text-button history-back" onClick={() => setDetail(null)}><ArrowLeft size={16} />Trở lại lịch sử</button><Result result={detail} user={user} send={() => setDetail(null)} /></>;
  return <><PageTitle title="Lịch sử đấu" />{error ? <Empty>{error}</Empty> : !rows ? <Spinner /> : !rows.length ? <Empty icon={History}>Chưa có trận đấu. Hãy bắt đầu cuộc đối đầu đầu tiên của bạn.</Empty> : <section className="table-panel public-data-table"><div className="table-scroll"><table><thead><tr><th>Trận đấu</th><th>Đối thủ</th><th>Tỷ số</th><th>Kết quả</th><th>Thời gian</th><th /></tr></thead><tbody>{rows.map(m => { const self = m.players.find(p => p.user.id === user.id), other = m.players.find(p => p.user.id !== user.id); return <tr key={m.id}><td><strong>{modes[m.mode]}</strong></td><td>{other?.user.displayName}</td><td><b>{self?.score}</b> — {other?.score}</td><td><span className={`result-tag ${self?.result}`}>{results[self?.result] || statuses[m.status]}</span></td><td className="small muted">{date(m.startedAt)}</td><td><button className="icon-button" aria-label={`Xem trận ${m.id}`} onClick={() => request(`/matches/${m.id}`).then(setDetail).catch(e => setError(e.message))}><ArrowUpRight size={20} /></button></td></tr>; })}</tbody></table></div></section>}</>;
}






