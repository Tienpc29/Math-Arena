import { BookOpen, LoaderCircle } from 'lucide-react';

export function Avatar({ user, large = false }) {
  return <span className={`avatar ${large ? 'large' : ''}`}>
    {user?.avatar && <img key={user.avatar} src={user.avatar} alt="" referrerPolicy="no-referrer" onError={e => { e.currentTarget.style.display = 'none'; }} />}
    <span>{(user?.displayName || '?').slice(0, 1).toUpperCase()}</span>
  </span>;
}
export function Button({ children, secondary, className = '', ...props }) {
  return <button className={`button ${secondary ? 'secondary' : ''} ${className}`} {...props}>{children}</button>;
}
export function Empty({ icon: Icon = BookOpen, children }) {
  return <div className="empty"><Icon size={30} strokeWidth={1.3} /><p>{children}</p></div>;
}
export function Spinner() {
  return <div className="loading"><LoaderCircle className="spin" /> Đang tải dữ liệu…</div>;
}
export function PageTitle({ eyebrow, title, description, children }) {
  return <div className="page-heading"><div>{eyebrow && <span className="eyebrow">{eyebrow}</span>}<h1>{title}</h1>{description && <p className="muted">{description}</p>}</div>{children}</div>;
}
export function Stat({ label, value, suffix, icon: Icon, note, inlineNote = false }) {
  return <article className={`stat-card${inlineNote ? ' stat-inline-note' : ''}`}><div className="stat-label">{label}<Icon size={17} /></div><div className="stat-body"><div className="stat-value">{value}<span className={suffix === '%' ? 'stat-percent' : undefined}>{suffix}</span></div>{inlineNote && note && <p className="stat-note">{note}</p>}</div>{!inlineNote && note && <p>{note}</p>}</article>;
}
