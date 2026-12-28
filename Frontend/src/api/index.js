import axios from 'axios'
import { keycloak } from '../auth.js'

// Toujours passer par l'API Gateway (9000), jamais par les ports 8081-8086
export const client = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:9000/api' })

// Ajoute le jeton Keycloak à chaque requête (rafraîchi s'il expire dans moins de 30 s)
client.interceptors.request.use(async (config) => {
  if (keycloak.authenticated) {
    try { await keycloak.updateToken(30) } catch {
      if (!keycloak.authenticated) throw new axios.Cancel('Session fermée') // auth.js ramène à l'accueil
    }
    config.headers.Authorization = `Bearer ${keycloak.token}`
  }
  return config
})

// MS01 – Offres (GET public ; écriture : COMMERCANT, ADMIN)
export const offersApi = {
  list: () => client.get('/offres'),
  aSauver: (jours = 2) => client.get('/offres/a-sauver', { params: { jours } }), // expirent bientôt
  create: (d) => client.post('/offres', d),
  update: (id, d) => client.put(`/offres/${id}`, d),
  remove: (id) => client.delete(`/offres/${id}`),
  get: (id) => client.get(`/offres/${id}`),
  categories: () => client.get('/offres/categories'),
  commander: (id, quantite) => client.post(`/offres/${id}/commander`, null, { params: { quantite } }), // CITOYEN
  mesCommandes: () => client.get('/commandes/miennes'), // passées (citoyen) ou reçues (commerçant)
  commandes: () => client.get('/commandes'), // toutes : ADMIN
  statutCommande: (id, statut) => client.patch(`/commandes/${id}/statut`, null, { params: { statut } }),
}

// MS04 – Dons, associations, besoins
export const donationsApi = {
  list: (params) => client.get('/donations', { params }), // associationId, statut
  create: (d) => client.post('/donations', d), // { offreId, associationId, quantite }  (ASSOCIATION, ADMIN)
  accept: (id) => client.patch(`/donations/${id}/accept`), // COMMERCANT, ADMIN
  refuse: (id, motif) => client.patch(`/donations/${id}/refuse`, { motif }), // COMMERCANT, ADMIN
  plan: (id, dateDebut, dateFin) => client.post(`/donations/${id}/slot`, { dateDebut, dateFin }), // COMMERCANT, ADMIN
  confirmSlot: (id) => client.patch(`/donations/${id}/slot/confirm`), // ASSOCIATION, ADMIN
  receive: (id) => client.patch(`/donations/${id}/receive`), // ASSOCIATION, ADMIN
  cancel: (id) => client.patch(`/donations/${id}/cancel`),
  history: (id) => client.get(`/donations/${id}/history`),
  associations: () => client.get('/associations'),
  annuaire: () => client.get('/associations/annuaire'), // public : associations vérifiées
  impact: (id) => client.get(`/associations/${id}/impact`), // dons reçus, quantité sauvée, CO2 estimé
  createAssociation: (d) => client.post('/associations', d), // { nom, adresse, telephone }
  verifyAssociation: (id) => client.patch(`/associations/${id}/verify`), // ADMIN
  needs: (params) => client.get('/needs', { params }),
  createNeed: (d) => client.post('/needs', d), // { associationId, categorie, quantite, urgence, dateLimite }
}

// MS03 – Événements (GET public ; écriture : ASSOCIATION, ADMIN)
export const eventsApi = {
  list: (params) => client.get('/events', { params }),
  get: (id) => client.get(`/events/${id}`),
  create: (d) => client.post('/events', d),
  action: (id, name) => client.patch(`/events/${id}/${name}`), // publish, cancel, close
  register: (id, participantId) => client.post(`/events/${id}/registrations`, { participantId }),
  unregister: (id, participantId) => client.delete(`/events/${id}/registrations/me`, { params: { participantId } }),
}

// MS02 – Articles / blog (GET public ; écriture : ADMIN)
export const articlesApi = {
  list: (params) => client.get('/articles', { params }),
  get: (id) => client.get(`/articles/${id}`),
  populaires: (limite = 3) => client.get('/articles/populaires', { params: { limite } }),
  categories: () => client.get('/categories'),
  create: (d) => client.post('/articles', d), // { titre, contenu, urlImage, categorieId, auteurId }
  action: (id, name) => client.patch(`/articles/${id}/${name}`), // publish, archive
  comments: (id) => client.get(`/articles/${id}/comments`),
  addComment: (id, d) => client.post(`/articles/${id}/comments`, d), // { contenu, auteurId }
  deleteComment: (id, auteurId) => client.delete(`/comments/${id}`, { params: { auteurId } }),
  like: (id, utilisateurId) => client.post(`/articles/${id}/likes`, { utilisateurId }),
  unlike: (id, utilisateurId) => client.delete(`/articles/${id}/likes`, { params: { utilisateurId } }),
}

// MS05 – Recettes
export const recipesApi = {
  list: (params) => client.get('/recettes', { params }),
  get: (id) => client.get(`/recettes/${id}`),
  courses: (id, utilisateurId) => client.get(`/recettes/${id}/liste-courses`, { params: { utilisateurId } }),
  recommended: (utilisateurId) => client.get('/recettes/recommandations', { params: { utilisateurId } }),
  sell: (id, d) => client.post(`/recettes/${id}/sell`, d), // { typeOffre, quantite }  (COMMERCANT, ADMIN)
  pantry: (utilisateurId) => client.get('/garde-manger', { params: { utilisateurId } }),
  addToPantry: (d) => client.post('/garde-manger', d), // { utilisateurId, nom, datePeremption }
  removeFromPantry: (id) => client.delete(`/garde-manger/${id}`),
  favorites: (utilisateurId) => client.get('/favoris', { params: { utilisateurId } }),
  addFavorite: (utilisateurId, recetteId, note) => client.post('/favoris', null, { params: { utilisateurId, recetteId, note } }),
  removeFavorite: (utilisateurId, recetteId) => client.delete('/favoris', { params: { utilisateurId, recetteId } }),
}

// MS06 – Intelligence (COMMERCANT, ASSOCIATION, ADMIN selon l'endpoint)
export const intelApi = {
  surplus: (merchantId, category) => client.get('/predictions/surplus', { params: { merchantId, category } }),
  reliable: () => client.get('/predictions/surplus/reliable'),
  alertes: (merchantId) => client.get('/predictions/surplus/alertes', { params: { merchantId } }),
  historique: (merchantId) => client.get('/predictions/historique', { params: { merchantId } }),
  recommend: (offerCategory) => client.get('/recommendations/associations', { params: { offerCategory } }),
  byAssociation: (id) => client.get(`/recommendations/association/${id}`),
  all: () => client.get('/recommendations/all'), // ADMIN
  refresh: () => client.post('/analysis/refresh'), // ADMIN
}
