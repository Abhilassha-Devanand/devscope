import api from './api';

export const githubService = {
  async getStatus() {
    const { data } = await api.get('/github/status');
    return data;
  },
  async getOAuthUrl() {
    const { data } = await api.get('/github/connect');
    return data;
  },
  async connectPublic(username) {
    const { data } = await api.post('/github/connect-public', { username }, { timeout: 90000 });
    return data;
  },
  async connectToken(token) {
    const { data } = await api.post('/github/connect-token', { token }, { timeout: 90000 });
    return data;
  },
  async sync() {
    const { data } = await api.post('/github/sync', null, { timeout: 90000 });
    return data;
  },
  async disconnect() {
    const { data } = await api.delete('/github/disconnect');
    return data;
  },
  async getAnalytics() {
    const { data } = await api.get('/github/analytics');
    return data;
  },
  async getRepositoryDetail(repoId) {
    const { data } = await api.get(`/github/repositories/${repoId}`);
    return data;
  },
};
