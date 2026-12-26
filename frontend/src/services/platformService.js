import api from './api';

export const platformService = {
  async getSummary() {
    const { data } = await api.get('/platforms/summary');
    return data;
  },
  async connectCodeforces(handle) {
    const { data } = await api.post('/platforms/codeforces', { handle }, { timeout: 30000 });
    return data;
  },
  async connectLeetCode(handle) {
    const { data } = await api.post('/platforms/leetcode', { handle }, { timeout: 30000 });
    return data;
  },
  async connectGfgLive(handle) {
    const { data } = await api.post('/platforms/geeksforgeeks/live', { handle }, { timeout: 30000 });
    return data;
  },
  async connectHackerRankLive(handle) {
    const { data } = await api.post('/platforms/hackerrank/live', { handle }, { timeout: 30000 });
    return data;
  },
  async saveManual(platform, payload) {
    const path = platform.toLowerCase();
    const { data } = await api.post(`/platforms/${path}`, payload);
    return data;
  },
  async resync(platform) {
    const { data } = await api.post(`/platforms/${platform.toLowerCase()}/sync`, null, { timeout: 30000 });
    return data;
  },
  async disconnect(platform) {
    const { data } = await api.delete(`/platforms/${platform.toLowerCase()}`);
    return data;
  },
};
