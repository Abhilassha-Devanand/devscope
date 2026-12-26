import api from './api';

export const skillService = {
  async runAssessment(targetRole) {
    const { data } = await api.post('/skills/assessment', { targetRole }, { timeout: 30000 });
    return data;
  },
  async getAssessment(targetRole) {
    const params = targetRole ? { targetRole } : {};
    const { data } = await api.get('/skills/assessment', { params });
    return data;
  },
  async getGaps(targetRole) {
    const params = targetRole ? { targetRole } : {};
    const { data } = await api.get('/skills/gaps', { params });
    return data;
  },
};
