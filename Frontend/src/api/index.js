import axios from 'axios'

// Toujours passer par l'API Gateway (9000), jamais par les ports 8081-8086
export const client = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:9000/api' })

// MS01 – Offres
export const offersApi = {
  list: () => client.get('/offres'),
  create: (d) => client.post('/offres', d),
  categories: () => client.get('/offres/categories'),
}
// MS04 – Dons et associations
// Vérifiez les chemins exacts des actions dans le Swagger de MS04 (port 8084)
export const donationsApi = {
  list: () => client.get('/donations'),
  create: (d) => client.post('/donations', d),
  action: (id, name) => client.patch(`/donations/${id}/${name}`), // accept, refuse, plan, received, cancel
  associations: () => client.get('/associations'),
  needs: () => client.get('/needs'),
  createNeed: (d) => client.post('/needs', d),
}
// MS03 – Événements
export const eventsApi = {
  list: () => client.get('/events'),
  create: (d) => client.post('/events', d),
  action: (id, name) => client.patch(`/events/${id}/${name}`), // publish, cancel, close
  register: (id, participantId) => client.post(`/events/${id}/registrations`, null, { params: { participantId } }),
}
// MS02 – Articles / blog
export const articlesApi = {
  list: () => client.get('/articles'),
  create: (d) => client.post('/articles', d),
  action: (id, name) => client.patch(`/articles/${id}/${name}`), // publish, archive
  comments: (id) => client.get('/comments', { params: { articleId: id } }),
}
// MS05 – Recettes
export const recipesApi = {
  list: () => client.get('/recettes'),
  pantry: () => client.get('/garde-manger'),
  favorites: () => client.get('/favoris'),
}
// MS06 – Intelligence
export const intelApi = {
  surplus: (merchantId, category) => client.get('/predictions/surplus', { params: { merchantId, category } }),
  recommend: (offerCategory) => client.get('/recommendations/associations', { params: { offerCategory } }),
}
