import { useCallback, useEffect, useState } from 'react';
import { ArrowLeft, ArrowRight, ArrowUpRight, Check, Plus, Radio, Swords, Trophy } from 'lucide-react';
import { Avatar, Button, Empty, PageTitle, Spinner } from './Common';

const statuses = { CHO: 'Đang chờ', DANG_DAU: 'Đang thi đấu', KET_THUC: 'Đã kết thúc', HUY: 'Đã hủy', CHO_DAU_LAI: 'Chờ đấu lại', HOAN_THANH: 'Hoàn thành' };

export default function TournamentsPanel({ request, user, action, busy, version }) {
  const [rows, setRows] = useState(null), [selected, setSelected] = useState(null), [error, setError] = useState(''), [code, setCode] = useState('');
  const reload = useCallback(() => request('/tournaments').then(items => setRows(items.filter(item => item.status !== 'HUY'))).catch(err => setError(err.message)), [request]);
  useEffect(() => { reload(); const timer = setInterval(reload, 5000); return () => clearInterval(timer); }, [reload, version]);
  const tournament = rows?.find(item => item.id === selected);
  async function create(event) {
    event.preventDefault(); const values = Object.fromEntries(new FormData(event.currentTarget));
    await action(async () => {
      const created = await request('/tournaments', { method: 'POST', body: { name: values.name, capacity: Number(values.capacity) } });
      await request('/tournaments/join', { method: 'POST', body: { code: created.code } });
      await reload(); setSelected(created.id);
    });
  }
  async function join(value) {
    await action(async () => { const joined = await request('/tournaments/join', { method: 'POST', body: { code: value } }); await reload(); setSelected(joined.id); });
  }
  async function exitTournament(cancel) {
    if(cancel && !confirm('Hủy giải đấu này? Giải và danh sách đăng ký sẽ được xóa.'))return;
    await action(async () => {
      await request(`/tournaments/${tournament.id}/${cancel ? 'cancel' : 'leave'}`, { method: 'POST' });
      await reload();
      setSelected(null);
    });
  }
  return <>
    {error && <p className="error-text">{error}</p>}
    {tournament ? <>
      <PageTitle title={tournament.name} />
      <button className="text-button" onClick={() => setSelected(null)}><ArrowLeft size={16} />Giải đấu đã tham gia</button>
      <section className="tournament-overview">
        <div><span className="eyebrow">MÃ GIẢI</span><h2>{tournament.code}</h2><span className="tag">{statuses[tournament.status]}</span></div>
        <div className="tournament-members">{tournament.players.map(player => <span className="member-chip" key={player.user.id}><Avatar user={player.user} />{player.user.displayName}</span>)}<span className="muted">{tournament.players.length}/{tournament.capacity} người</span></div>
        {tournament.status === 'CHO' && <div className="tournament-buttons">{tournament.ownerId === user.id ? <>
          <Button disabled={busy || tournament.players.length !== tournament.capacity} onClick={() => action(async () => { await request(`/tournaments/${tournament.id}/start`, { method: 'POST' }); await reload(); })}>Bắt đầu giải<Swords size={17} /></Button>
          <Button className="danger" disabled={busy} onClick={() => exitTournament(true)}>Hủy giải đấu</Button>
        </> : <Button className="danger" disabled={busy} onClick={() => exitTournament(false)}>Rời giải đấu</Button>}</div>}
      </section>
      {tournament.champion && <div className="champion-banner"><Trophy size={34} /><div><span className="eyebrow">NHÀ VÔ ĐỊCH</span><h2>{tournament.champion.displayName}</h2></div></div>}
      {tournament.brackets.length ? <div className="bracket-board">{Array.from({ length: tournament.capacity === 8 ? 3 : 2 }, (_, index) => index + 1).map(round => <section className="bracket-round" key={round}>
        <h3>{round === (tournament.capacity === 8 ? 3 : 2) ? 'Chung kết' : round === 1 && tournament.capacity === 8 ? 'Tứ kết' : 'Bán kết'}</h3>
        <div>{tournament.brackets.filter(bracket => bracket.round === round).map(bracket => <article className="bracket-match" key={bracket.id}>
          <span className="bracket-status">CẶP {bracket.position} · {statuses[bracket.status]}</span>
          {[bracket.playerOne, bracket.playerTwo].map((player, index) => <div className={player?.id === bracket.winnerId ? 'bracket-winner' : ''} key={index}><span>{player?.displayName || 'Chờ kết quả vòng trước'}</span>{player?.id === bracket.winnerId && <Check size={15} />}</div>)}
        </article>)}</div>
      </section>)}</div> : <Empty icon={Swords}>{tournament.status === 'HUY' ? 'Giải đấu đã được chủ giải hủy.' : 'Nhánh đấu sẽ xuất hiện khi chủ giải bắt đầu.'}</Empty>}
      {tournament.status !== 'HUY' && <div className="rules-note"><Radio size={19} /><p>Giữ trang mở để duy trì kết nối. Trận tự bắt đầu khi đủ hai người trực tuyến và không ở phòng/trận khác. Câu phụ phân định tối đa 5 câu trước khi xét tiêu chí phụ.</p></div>}
    </> : <>
      <div className="lower-grid tournament-forms">
        <section className="join-panel"><h3>Tạo 1 giải đấu</h3>
          <form onSubmit={create}><label>Tên giải<input name="name" required maxLength={120} placeholder="Ví dụ: Thử thách cuối tuần" /></label><label>Quy mô<select name="capacity" aria-label="Quy mô giải đấu"><option value="4">4 người · Bán kết & chung kết</option><option value="8">8 người · Tứ kết đến chung kết</option></select></label><Button disabled={busy}>Tạo và tham gia giải<Plus size={17} /></Button></form>
        </section>
        <section className="join-panel"><h3>Nhập mã giải đấu</h3><form className="inline-form" onSubmit={event => { event.preventDefault(); join(code); }}><input aria-label="Mã giải" value={code} onChange={event => setCode(event.target.value.toUpperCase())} required maxLength={12} placeholder="Mã giải đấu" /><Button disabled={busy}>Tham gia<ArrowRight size={16} /></Button></form></section>
      </div>
      <div className="section-heading"><h2>Giải đấu đã tham gia</h2></div>
      {!rows ? <Spinner /> : !rows.length ? <Empty icon={Trophy}>Bạn chưa tham gia giải đấu nào. Nhập mã hoặc tạo và tham gia một giải.</Empty> : <div className="tournament-list">{rows.map(item => <button key={item.id} onClick={() => setSelected(item.id)}><Trophy size={25} /><div><strong>{item.name}</strong><span>{item.players.length}/{item.capacity} người · {statuses[item.status]}</span></div><ArrowUpRight size={19} /></button>)}</div>}
    </>}
  </>;
}
