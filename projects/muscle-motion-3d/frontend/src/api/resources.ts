import api from './http';

export async function listModels(params?: Record<string, string>) {
  const { data } = await api.get('/models', { params });
  return data;
}

export async function listMotions(params?: { action_type?: string }) {
  const { data } = await api.get('/motions', { params });
  return data;
}

export async function getMotion(id: number) {
  const { data } = await api.get(`/motions/${id}`);
  return data;
}

export async function listConfigs() {
  const { data } = await api.get('/configs');
  return data;
}

export async function saveConfig(body: {
  config_name: string;
  camera_state?: unknown;
  visible_layers?: unknown;
  selected_muscles?: unknown;
  params_json?: unknown;
}) {
  const { data } = await api.post('/configs', body);
  return data;
}

export async function listLogs(params?: Record<string, string>) {
  const { data } = await api.get('/logs', { params });
  return data;
}

export async function postLog(action_type: string, action_detail?: unknown) {
  const { data } = await api.post('/logs', { action_type, action_detail });
  return data;
}
