// Utilisateur simulé en attendant l'authentification (JWT non implémenté côté gateway)
export const CURRENT_USER = { id: 'user-1', role: 'COMMERCANT' }

export const TYPES_OFFRE = { OFFRE_GRATUITE: 'Gratuite', OFFRE_PAYANTE: 'Payante' }
export const TYPES_EVENT = ['COLLECTE', 'ATELIER', 'DISTRIBUTION']
export const DIFFICULTES = { FACILE: 'Facile', MOYEN: 'Moyen', DIFFICILE: 'Difficile' }

// Libellé + couleur de badge pour chaque statut (StatutOffre, StatutDon, StatutEvenement, StatutArticle)
export const STATUTS = {
  DISPONIBLE: ['Disponible', 'ok'], RESERVEE: ['Réservée', 'warn'], EXPIREE: ['Expirée', 'off'], ANNULE: ['Annulé', 'off'],
  DEMANDE: ['Demande', 'warn'], ACCEPTE: ['Accepté', 'ok'], REFUSE: ['Refusé', 'off'], PLANIFIE: ['Planifié', 'ok'], RECU: ['Reçu', 'off'],
  BROUILLON: ['Brouillon', 'warn'], OUVERT: ['Ouvert', 'ok'], COMPLET: ['Complet', 'warn'], TERMINE: ['Terminé', 'off'],
  PUBLIE: ['Publié', 'ok'], ARCHIVE: ['Archivé', 'off'],
}
