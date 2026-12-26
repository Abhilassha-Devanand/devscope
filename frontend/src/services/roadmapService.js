import api from './api';

export const roadmapService = {
  async list() {
    const { data } = await api.get('/roadmaps');
    return data;
  },
  async generate(payload) {
    const { data } = await api.post('/roadmaps/generate', payload, { timeout: 30000 });
    return data;
  },
  async toggleTask(taskId, completed) {
    const { data } = await api.patch(`/roadmaps/tasks/${taskId}`, { completed });
    return data;
  },
  async remove(roadmapId) {
    const { data } = await api.delete(`/roadmaps/${roadmapId}`);
    return data;
  },
};
