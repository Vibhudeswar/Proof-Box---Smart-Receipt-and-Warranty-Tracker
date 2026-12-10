import api from './api';

export const receiptService = {
  async uploadReceipt(productId, file) {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await api.post(`/products/${productId}/receipts`, formData);
    return data;
  },

  async classifyText(text, fileName) {
    const { data } = await api.post('/receipts/classify', { text, fileName });
    return data;
  },

  async classifyFile(file, text = '') {
    const formData = new FormData();
    formData.append('file', file);
    if (text) formData.append('text', text);
    const { data } = await api.post('/receipts/classify-file', formData);
    return data;
  },

  async fetchReceiptBlob(receiptId, download = false) {
    const endpoint = download ? `/receipts/${receiptId}/download` : `/receipts/${receiptId}/view`;
    const response = await api.get(endpoint, { responseType: 'blob' });
    return response.data;
  },

  async deleteReceipt(receiptId) {
    await api.delete(`/receipts/${receiptId}`);
  },
};
