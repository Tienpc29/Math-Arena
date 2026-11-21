import { useEffect, useState } from 'react';
import { BookOpen, Check, ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight, LoaderCircle, Plus, RotateCcw, Search, Swords, Users, X } from 'lucide-react';
import { Button, Empty, PageTitle, Spinner, Stat } from './Common';

const defaultQuestions = { id: '', search: '', difficulty: '', status: '', page: 0, size: 25 };
const defaultUsers = { id: '', search: '', role: '', status: '', page: 0, size: 25 };
const difficulties = { DE: 'Dễ', TRUNG_BINH: 'Trung bình', KHO: 'Khó' };

function Pagination({ data, size, loading, onPage, onSize }) {
  return <div className="pagination">
    <label>Số dòng / trang<select aria-label="Số dòng mỗi trang" value={size} onChange={event => onSize(Number(event.target.value))}>{[10, 25, 50, 100].map(value => <option key={value} value={value}>{value}</option>)}<option value={0}>Tất cả</option></select></label>
    <div className="pagination-buttons">
      <button className="icon-button" disabled={data.first || loading} onClick={() => onPage(0)} aria-label="Trang đầu"><ChevronsLeft size={17} /></button>
      <button className="icon-button" disabled={data.first || loading} onClick={() => onPage(data.number - 1)} aria-label="Trang trước"><ChevronLeft size={17} /></button>
      <span>Trang {data.totalPages ? data.number + 1 : 0} / {data.totalPages}</span>
      <button className="icon-button" disabled={data.last || loading} onClick={() => onPage(data.number + 1)} aria-label="Trang sau"><ChevronRight size={17} /></button>
      <button className="icon-button" disabled={data.last || loading} onClick={() => onPage(data.totalPages - 1)} aria-label="Trang cuối"><ChevronsRight size={17} /></button>
    </div>
  </div>;
}

export default function AdminPanel({ request, action, busy, user }) {
  const [section, setSection] = useState('questions'), [stats, setStats] = useState(null);
  const [questionFilters, setQuestionFilters] = useState(defaultQuestions), [userFilters, setUserFilters] = useState(defaultUsers);
  const [drafts, setDrafts] = useState({ questions: { id: '', search: '' }, users: { id: '', search: '' } });
  const [data, setData] = useState(null), [loading, setLoading] = useState(true), [error, setError] = useState(''), [editing, setEditing] = useState(null), [revision, setRevision] = useState(0);
  const questions = section === 'questions';
  const filters = questions ? questionFilters : userFilters;
  const draft = drafts[section];
  function updateFilters(patch) { (questions ? setQuestionFilters : setUserFilters)(current => ({ ...current, ...patch, page: patch.page ?? 0 })); }
  function updateDraft(patch) { setDrafts(current => ({ ...current, [section]: { ...current[section], ...patch } })); }
  useEffect(() => { let live = true; request('/admin/stats').then(value => live && setStats(value)).catch(err => live && setError(err.message)); return () => { live = false; }; }, [request, revision]);
  useEffect(() => {
    let live = true; setLoading(true); setError('');
    const params = new URLSearchParams();
    Object.entries(filters).forEach(([key, value]) => { if (value !== '') params.set(key, String(value)); });
    request(`/admin/${section}?${params}`).then(value => { if (live) setData(value); }).catch(err => { if (live) { setError(err.message); setData(null); } }).finally(() => live && setLoading(false));
    return () => { live = false; };
  }, [request, section, filters, revision]);
  function selectSection(next) { setSection(next); setData(null); }
  function resetFilters() { (questions ? setQuestionFilters : setUserFilters)({ ...(questions ? defaultQuestions : defaultUsers), size: filters.size }); setDrafts(current => ({ ...current, [section]: { id: '', search: '' } })); }
  function search(event) { event.preventDefault(); updateFilters({ id: draft.id.trim(), search: draft.search.trim() }); }
  async function save(event) {
    event.preventDefault(); const values = Object.fromEntries(new FormData(event.currentTarget));
    ['optionA', 'optionB', 'optionC', 'optionD'].forEach(key => { values[key] = Number(values[key]); });
    await action(async () => { await request(`/admin/questions${editing.id ? `/${editing.id}` : ''}`, { method: editing.id ? 'PUT' : 'POST', body: values }); setEditing(null); setRevision(value => value + 1); });
  }
  async function hideQuestion(question) { await action(async () => { await request(`/admin/questions/${question.id}`, { method: 'DELETE' }); setRevision(value => value + 1); }); }
  async function changeUserStatus(account) { await action(async () => { await request(`/admin/users/${account.id}/status`, { method: 'PUT', body: { status: account.status === 'HOAT_DONG' ? 'KHOA' : 'HOAT_DONG' } }); setRevision(value => value + 1); }); }
  return <>
    <PageTitle title="Khu vực quản trị" />
    {stats && <div className="stat-grid"><Stat label="TÀI KHOẢN" value={stats.users} icon={Users} note="Người chơi và quản trị viên" /><Stat label="CÂU HỎI" value={stats.questions} icon={BookOpen} note="Toàn bộ ngân hàng đã lưu" /><Stat label="TRẬN ĐẤU" value={stats.matches} icon={Swords} note={`${stats.tournaments} giải đấu đã tạo`} /></div>}
    <div className="admin-tabs"><button className={questions ? 'active' : ''} onClick={() => selectSection('questions')}>Ngân hàng câu hỏi</button><button className={!questions ? 'active' : ''} onClick={() => selectSection('users')}>Người dùng</button></div>
    <section className="admin-filter-panel">
      <form className="admin-search-form" onSubmit={search}>
        <label>Tìm theo ID<input aria-label={questions ? 'ID câu hỏi' : 'ID người dùng'} inputMode="numeric" pattern="[0-9]*" maxLength={19} value={draft.id} onChange={event => updateDraft({ id: event.target.value })} placeholder={questions ? 'Nhập ID câu hỏi' : 'Nhập ID người dùng'} /></label>
        <label>{questions ? 'Nội dung câu hỏi' : 'Tên hoặc tài khoản'}<input aria-label={questions ? 'Nội dung câu hỏi' : 'Tên hoặc tài khoản'} maxLength={120} value={draft.search} onChange={event => updateDraft({ search: event.target.value })} placeholder={questions ? 'Tìm trong nội dung…' : 'Tìm tên hiển thị, username…'} /></label>
        <Button disabled={busy}><Search size={16} />Tìm kiếm</Button>
      </form>
      <div className="admin-filter-row">
        {questions ? <label>Độ khó<select aria-label="Lọc độ khó" value={filters.difficulty} onChange={event => updateFilters({ difficulty: event.target.value })}><option value="">Tất cả độ khó</option>{Object.entries(difficulties).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label> : <label>Vai trò<select aria-label="Lọc vai trò" value={filters.role} onChange={event => updateFilters({ role: event.target.value })}><option value="">Tất cả vai trò</option><option value="USER">Người chơi</option><option value="ADMIN">Quản trị viên</option></select></label>}
        <label>Trạng thái<select aria-label="Lọc trạng thái" value={filters.status} onChange={event => updateFilters({ status: event.target.value })}><option value="">Tất cả trạng thái</option>{questions ? <><option value="DANG_DUNG">Đang dùng</option><option value="TAM_AN">Đã ẩn</option></> : <><option value="HOAT_DONG">Hoạt động</option><option value="KHOA">Đã khóa</option></>}</select></label>
        <button className="text-button" onClick={resetFilters}><RotateCcw size={15} />Xóa bộ lọc</button>
        {questions && <Button className="add-question" onClick={() => setEditing({})} disabled={busy}>Thêm câu hỏi<Plus size={16} /></Button>}
      </div>
    </section>
    {error && <p className="error-text" role="alert">{error}</p>}
    {!data ? loading ? <Spinner /> : null : <section className="table-panel admin-table" aria-busy={loading}>
      <div className="table-title"><h3>{questions ? 'Danh sách câu hỏi' : 'Danh sách người dùng'} <span className="table-count">{data.totalElements}</span></h3>{loading && <LoaderCircle className="spin" size={17} />}</div>
      <div className="table-scroll"><table><thead>{questions ? <tr><th>ID</th><th>Nội dung</th><th>Đáp án đúng</th><th>Độ khó</th><th>Trạng thái</th><th>Thao tác</th></tr> : <tr><th>ID</th><th>Người dùng</th><th>Tài khoản</th><th>Elo</th><th>Vai trò</th><th>Trạng thái</th><th>Thao tác</th></tr>}</thead>
        <tbody>{questions ? data.items.map(question => <tr key={question.id} data-record-id={question.id}><td className="record-id">#{question.id}</td><td className="question-content-cell"><strong>{question.content}</strong><small className="cell-sub">{['A', 'B', 'C', 'D'].map(letter => `${letter}. ${question[`option${letter}`]}`).join(' · ')}</small></td><td><span className="tag">{question.correctOption}</span></td><td>{difficulties[question.difficulty]}</td><td><span className={`management-status ${question.status}`}>{question.status === 'DANG_DUNG' ? 'Đang dùng' : 'Đã ẩn'}</span></td><td className="management-actions"><button className="text-button" onClick={() => setEditing(question)} disabled={busy}>Sửa</button><button className="text-button danger" disabled={busy || question.status === 'TAM_AN'} onClick={() => hideQuestion(question)}>Ẩn</button></td></tr>) : data.items.map(account => <tr key={account.id} data-record-id={account.id}><td className="record-id">#{account.id}</td><td>{account.displayName}{account.id === user.id && <small className="cell-sub">Tài khoản của bạn</small>}</td><td>{account.username}</td><td>{account.role === 'ADMIN' ? '—' : account.rating}</td><td>{account.role === 'ADMIN' ? 'Quản trị viên' : 'Người chơi'}</td><td><span className={`management-status ${account.status}`}>{account.status === 'HOAT_DONG' ? 'Hoạt động' : 'Đã khóa'}</span></td><td><button className="text-button" disabled={busy || account.id === user.id} onClick={() => changeUserStatus(account)}>{account.status === 'HOAT_DONG' ? 'Khóa' : 'Mở khóa'}</button></td></tr>)}</tbody>
      </table></div>
      {!data.items.length && <Empty>Không tìm thấy {questions ? 'câu hỏi' : 'người dùng'} phù hợp. Thử xóa bộ lọc hoặc đổi ID.</Empty>}
      <Pagination data={data} size={filters.size} loading={loading || busy} onPage={page => updateFilters({ page })} onSize={size => updateFilters({ size })} />
    </section>}
    {editing && <div className="modal-backdrop"><section className="edit-modal" role="dialog" aria-modal="true" aria-label={editing.id ? `Sửa câu hỏi #${editing.id}` : 'Thêm câu hỏi'}><div className="section-heading"><h2>{editing.id ? `Sửa câu hỏi #${editing.id}` : 'Thêm câu hỏi'}</h2><button className="icon-button" onClick={() => setEditing(null)} aria-label="Đóng" disabled={busy}><X /></button></div>
      <form onSubmit={save}>
        <label>Nội dung<input name="content" defaultValue={editing.content || ''} required maxLength={2000} /></label>
        <div className="option-fields">{['A', 'B', 'C', 'D'].map(letter => <label key={letter}>Lựa chọn {letter}<input type="number" step="1" name={`option${letter}`} defaultValue={editing[`option${letter}`] ?? ''} required min={-2147483648} max={2147483647} /></label>)}</div>
        <div className="option-fields"><label>Đáp án đúng<select name="correctOption" aria-label="Đáp án đúng" defaultValue={editing.correctOption || 'A'}>{['A', 'B', 'C', 'D'].map(letter => <option key={letter}>{letter}</option>)}</select></label><label>Độ khó<select name="difficulty" aria-label="Độ khó" defaultValue={editing.difficulty || 'DE'}>{Object.entries(difficulties).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label></div>
        <label>Lời giải<textarea name="explanation" defaultValue={editing.explanation || ''} required maxLength={4000} rows={3} /></label>
        <label>Trạng thái<select name="status" aria-label="Trạng thái câu hỏi" defaultValue={editing.status || 'DANG_DUNG'}><option value="DANG_DUNG">Đang dùng</option><option value="TAM_AN">Đã ẩn</option></select></label>
        <Button disabled={busy}>{busy && <LoaderCircle className="spin" size={17} />}Lưu câu hỏi<Check size={17} /></Button>
      </form>
    </section></div>}
  </>;
}
