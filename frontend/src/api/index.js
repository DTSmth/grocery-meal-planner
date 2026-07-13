import client from './client'

export const authApi = {
  register: (data) => client.post('/auth/register', data).then(r => r.data),
  login: (data) => client.post('/auth/login', data).then(r => r.data),
}

export const mealsApi = {
  list: () => client.get('/meals').then(r => r.data),
  get: (id) => client.get(`/meals/${id}`).then(r => r.data),
  create: (data) => client.post('/meals', data).then(r => r.data),
  delete: (id) => client.delete(`/meals/${id}`),
  importUrl: (url) => client.post('/meals/import-url', { url }).then(r => r.data),
}

export const pantryApi = {
  list: () => client.get('/pantry').then(r => r.data),
  add: (data) => client.post('/pantry', data).then(r => r.data),
  remove: (id) => client.delete(`/pantry/${id}`),
}

export const planApi = {
  getWeek: (start, end) => client.get('/plan', { params: { start, end } }).then(r => r.data),
  addEntry: (data) => client.post('/plan', data).then(r => r.data),
  updateServings: (id, servingScale) => client.patch(`/plan/${id}/servings`, { servingScale }).then(r => r.data),
  removeEntry: (id) => client.delete(`/plan/${id}`),
}

export const shoppingApi = {
  get: (start, end) => client.get('/shopping-list', { params: { start, end } }).then(r => r.data),
}

export const suggestionsApi = {
  get: () => client.get('/suggestions').then(r => r.data),
}

export const householdApi = {
  get: () => client.get('/household').then(r => r.data),
  getMembers: () => client.get('/household/members').then(r => r.data),
  invite: () => client.post('/household/invite').then(r => r.data),
  acceptInvite: (token) => client.post(`/household/invitations/${token}/accept`).then(r => r.data),
}
