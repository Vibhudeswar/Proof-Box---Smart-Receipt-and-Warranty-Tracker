import api from './api';

export const productService = {
  async getProducts(params = {}) {
    const cleanParams = {};
    if (params.search?.trim()) cleanParams.search = params.search.trim();
    if (params.category && params.category !== 'ALL') cleanParams.category = params.category;
    if (params.status && params.status !== 'ALL') cleanParams.status = params.status;
    const { data } = await api.get('/products', { params: cleanParams });
    return data;
  },

  async getCategories() {
    const { data } = await api.get('/products/categories');
    return data;
  },

  async getProductDetail(id) {
    const { data } = await api.get(`/products/${id}`);
    return data;
  },

  async createProduct(payload) {
    const { data } = await api.post('/products', payload);
    return data;
  },

  async updateProduct(id, payload) {
    const { data } = await api.put(`/products/${id}`, payload);
    return data;
  },

  async deleteProduct(id) {
    await api.delete(`/products/${id}`);
  },
};
