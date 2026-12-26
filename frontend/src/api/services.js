import { api } from './client.js'

export const authApi = {
  login: (credentials) => api.post('/auth/login', credentials).then(({ data }) => data),
  signup: (details) => api.post('/auth/signup', details).then(({ data }) => data),
}

export const matchApi = {
  list: () => api.get('/matches').then(({ data }) => data),
  balls: (matchId, since = 0) =>
    api.get(`/matches/${encodeURIComponent(matchId)}/balls`, { params: { since } }).then(({ data }) =>
      Array.isArray(data) ? data : data.balls),
  enableSimulation: (matchId) =>
    api.post(`/matches/${encodeURIComponent(matchId)}/simulate`).then(({ data }) => data),
}

export const predictionApi = {
  submit: (matchId, runsBucket) =>
    api.post(`/matches/${encodeURIComponent(matchId)}/predictions`, { runsBucket }).then(({ data }) => data),
  leaderboard: (matchId) =>
    api.get(`/matches/${encodeURIComponent(matchId)}/leaderboard`).then(({ data }) => data),
}

export const chatApi = {
  send: (matchId, message) =>
    api.post(`/matches/${encodeURIComponent(matchId)}/chat`, { message }).then(({ data }) => data),
}

export const askApi = {
  ask: (matchId, question) =>
    api.post(`/matches/${encodeURIComponent(matchId)}/ask`, { question }).then(({ data }) => data),
}
