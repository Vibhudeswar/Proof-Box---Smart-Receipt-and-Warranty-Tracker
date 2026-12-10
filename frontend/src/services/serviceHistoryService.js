import api from './api';

export const serviceHistoryService = {
  async getAll() {
    const { data } = await api.get('/service-history');
    return data;
  },

  async getByProduct(productId) {
    const { data } = await api.get(`/products/${productId}/service-history`);
    return data;
  },

  async create(productId, payload) {
    const { data } = await api.post(`/products/${productId}/service-history`, payload);
    return data;
  },

  async update(recordId, payload) {
    const { data } = await api.put(`/service-history/${recordId}`, payload);
    return data;
  },

  async remove(recordId) {
    await api.delete(`/service-history/${recordId}`);
  },
};
