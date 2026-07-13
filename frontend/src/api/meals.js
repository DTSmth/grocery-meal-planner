import client from './client'

export const mealsApi = {
  list: () => client.get('/meals').then(r => r.data),
  get: (id) => client.get(`/meals/${id}`).then(r => r.data),
  create: (data) => client.post('/meals', data).then(r => r.data),
  delete: (id) => client.delete(`/meals/${id}`),
  importUrl: (url) => client.post('/meals/import-url', { url }).then(r => r.data),
}
