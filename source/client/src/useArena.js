import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from './api';

export function useArena(token, notify) {
  const [state, setState] = useState(null);
  const [connection, setConnection] = useState('offline');
  const [offset, setOffset] = useState(0);
  const [refresh, setRefresh] = useState(0);
  const [tournamentVersion, setTournamentVersion] = useState(0);
  const socket = useRef(null);
  const notifyRef = useRef(notify);
  notifyRef.current = notify;
  useEffect(() => {
    setState(null);
    if (!token) return;
    let cancelled = false, timer, heartbeat, replaced = false, newestVersion = 0;
    let reconnectDelay = 600;
    async function connect() {
      if (cancelled) return;
      setConnection('connecting');
      try {
        const { ticket } = await api('/auth/ws-ticket', token, { method: 'POST' });
        if (cancelled) return;
        const ws = new WebSocket(`${location.protocol === 'https:' ? 'wss:' : 'ws:'}//${location.host}/ws?ticket=${encodeURIComponent(ticket)}`);
        socket.current = ws;
        ws.onopen = () => {
          if (cancelled) { ws.close(); return; }
          reconnectDelay = 600;
          setConnection('online');
          heartbeat = setInterval(() => { if (ws.readyState === WebSocket.OPEN) ws.send(JSON.stringify({ type: 'PING', clientTime: Date.now() })); }, 10000);
        };
        ws.onmessage = ({ data }) => {
          if (cancelled) return;
          let event;
          try { event = JSON.parse(data); } catch { return; }
          if (event.type === 'SESSION_REPLACED') {
            replaced = true; setConnection('replaced');
            notifyRef.current('Tab khác đã tiếp quản. Bạn có thể tiếp quản lại bằng nút Kết nối.');
            return;
          }
          if (event.type === 'PONG') {
            setOffset(event.serverTime - (Date.now() + event.data.clientTime) / 2);
            return;
          }
          if (event.serverTime) setOffset(event.serverTime - Date.now());
          if (event.type === 'STATE' && event.version > newestVersion) { newestVersion = event.version; setState(event.data); }
          if (event.type === 'ERROR') notifyRef.current(event.data.message);
          if (event.type === 'TOURNAMENT_UPDATED') setTournamentVersion(v => v + 1);
          if (event.type === 'DAP_AN_DA_NHAN' && typeof event.data.correct === 'boolean') notifyRef.current(event.data.correct ? 'Chính xác! +10 điểm' : 'Chưa đúng. −5 điểm, nghỉ 3 giây.', event.data.correct ? 'success' : 'error');
        };
        ws.onclose = ({ code }) => {
          clearInterval(heartbeat);
          if (cancelled) return;
          if (replaced || code === 4001 || code === 4003) { setConnection(code === 4003 ? 'blocked' : 'replaced'); return; }
          setConnection('offline');
          timer = setTimeout(connect, reconnectDelay);
          reconnectDelay = Math.min(reconnectDelay * 1.5, 2000);
        };
        ws.onerror = () => ws.close();
      } catch (error) {
        if (cancelled) return;
        setConnection(error.status === 401 ? 'expired' : 'offline');
        if (error.status !== 401) timer = setTimeout(connect, 2000);
      }
    }
    connect();
    return () => { cancelled = true; clearTimeout(timer); clearInterval(heartbeat); socket.current?.close(); socket.current = null; };
  }, [token, refresh]);
  const send = useCallback((type, payload = {}) => {
    if (socket.current?.readyState !== WebSocket.OPEN) { notifyRef.current('WebSocket chưa kết nối. Vui lòng chờ hoặc kết nối lại.'); return false; }
    socket.current.send(JSON.stringify({ type, ...payload }));
    return true;
  }, []);
  const refreshState = useCallback(async () => { const next = await api('/state', token); setState(next); return next; }, [token]);
  return { state, connection, send, offset, refreshState, reconnect: () => setRefresh(v => v + 1), tournamentVersion };
}
