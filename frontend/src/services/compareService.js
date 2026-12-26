import api from './api';

export const compareService = {
  async compare(targetType, identifier) {
    const { data } = await api.post('/compare/developers', { targetType, identifier }, { timeout: 35000 });
    return data;
  },
  async getPublicUsers() {
    const { data } = await api.get('/compare/public-users');
    return data;
  },
  async getHistory() {
    const { data } = await api.get('/compare/history');
    return data;
  },
  async getSaved(id) {
    const { data } = await api.get(`/compare/${id}`);
    return data;
  },
  async remove(id) {
    const { data } = await api.delete(`/compare/${id}`);
    return data;
  },
};
