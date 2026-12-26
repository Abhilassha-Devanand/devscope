import api from './api';

export const profileService = {
  async getHealth() {
    const { data } = await api.get('/health');
    return data;
  },
  async getDashboardSummary() {
    const { data } = await api.get('/dashboard/summary');
    return data;
  },
  async getProfile() {
    const { data } = await api.get('/profile');
    return data;
  },
  async updateProfile(payload) {
    const { data } = await api.put('/profile', payload);
    return data;
  },
  async updateUsername(username) {
    const { data } = await api.put('/profile/username', { username });
    return data;
  },
  async changePassword(currentPassword, newPassword) {
    const { data } = await api.put('/profile/password', { currentPassword, newPassword });
    return data;
  },
  async getSkillCatalog() {
    const { data } = await api.get('/skills/catalog');
    return data;
  },
  async upsertSkill(payload) {
    const { data } = await api.post('/profile/skills', payload);
    return data;
  },
  async deleteSkill(userSkillId) {
    const { data } = await api.delete(`/profile/skills/${userSkillId}`);
    return data;
  },
  async triggerSync() {
    const { data } = await api.post('/profile/sync');
    return data;
  },
};
