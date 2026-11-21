export async function api(path, token, options = {}) {
  const multipart = options.body instanceof FormData;
  const response = await fetch(`/api${path}`, {
    ...options,
    headers: { ...(!multipart ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}), ...options.headers },
    ...(options.body ? { body: multipart ? options.body : JSON.stringify(options.body) } : {}),
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(data.message || (response.status === 403 ? 'Bạn không có quyền thực hiện thao tác này.' : 'Không kết nối được với server.'));
    error.status = response.status;
    throw error;
  }
  return data;
}
