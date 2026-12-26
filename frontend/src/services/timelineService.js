import api from './api';

export const timelineService = {
  async getTimeline() {
    const { data } = await api.get('/timeline');
    return data;
  },
  async addMilestone(payload) {
    const { data } = await api.post('/timeline/milestones', payload);
    return data;
  },
  async deleteMilestone(id) {
    const { data } = await api.delete(`/timeline/milestones/${id}`);
    return data;
  },
};
