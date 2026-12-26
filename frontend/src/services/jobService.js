import api from './api';

export const jobService = {
  async analyze(payload) {
    const { data } = await api.post('/jobs/analyze', payload, { timeout: 30000 });
    return data;
  },
  async getHistory() {
    const { data } = await api.get('/jobs/history');
    return data;
  },
  async getReport(jobId) {
    const { data } = await api.get(`/jobs/${jobId}`);
    return data;
  },
  async prepare(jobId) {
    const { data } = await api.post(`/jobs/${jobId}/prepare`, null, { timeout: 30000 });
    return data;
  },
  async confirmSkill(jobId, skillName) {
    const { data } = await api.post(`/jobs/${jobId}/confirm-skill`, { skillName });
    return data;
  },
  async remove(jobId) {
    const { data } = await api.delete(`/jobs/${jobId}`);
    return data;
  },
};
