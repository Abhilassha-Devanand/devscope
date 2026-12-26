import api from './api';

export const aiService = {
  async sendMessage(message, sessionId) {
    const { data } = await api.post('/ai/chat', { message, sessionId }, { timeout: 30000 });
    return data;
  },
  async getSessions() {
    const { data } = await api.get('/ai/sessions');
    return data;
  },
  async getMessages(sessionId) {
    const { data } = await api.get(`/ai/sessions/${sessionId}`);
    return data;
  },
  async deleteSession(sessionId) {
    const { data } = await api.delete(`/ai/sessions/${sessionId}`);
    return data;
  },
};
