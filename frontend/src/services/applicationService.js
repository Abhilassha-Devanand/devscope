import api from './api';

export const applicationService = {
  async list() {
    const { data } = await api.get('/applications');
    return data;
  },
  async create(payload) {
    const { data } = await api.post('/applications', payload);
    return data;
  },
  async update(id, payload) {
    const { data } = await api.put(`/applications/${id}`, payload);
    return data;
  },
  async remove(id) {
    const { data } = await api.delete(`/applications/${id}`);
    return data;
  },
};
