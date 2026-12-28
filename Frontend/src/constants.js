export const TYPES_OFFRE = { OFFRE_GRATUITE: 'Gratuite', OFFRE_PAYANTE: 'Payante' }
export const TYPES_EVENT = ['COLLECTE', 'ATELIER', 'DISTRIBUTION']
export const DIFFICULTES = { FACILE: 'Facile', MOYEN: 'Moyen', DIFFICILE: 'Difficile' }
export const TYPES_EVENT_LIBELLES = { COLLECTE: 'Collecte', ATELIER: 'Atelier', DISTRIBUTION: 'Distribution' }
export const URGENCES = ['FAIBLE', 'MOYENNE', 'ELEVEE']
export const ROLE_LABELS = { ADMIN: 'Administrateur', COMMERCANT: 'Commerçant', ASSOCIATION: 'Association', CITOYEN: 'Citoyen' }

// Libellé + couleur de badge pour chaque statut (StatutOffre, StatutDon, StatutEvenement, StatutArticle, Urgence)
export const STATUTS = {
  DISPONIBLE: ['Disponible', 'ok'], RESERVEE: ['Réservée', 'warn'], EXPIREE: ['Expirée', 'off'], ANNULEE: ['Annulée', 'off'],
  DEMANDE: ['À traiter', 'warn'], ACCEPTE: ['Accepté', 'ok'], REFUSE: ['Refusé', 'off'], PLANIFIE: ['Planifié', 'ok'], RECU: ['Reçu', 'off'], ANNULE: ['Annulé', 'off'],
  BROUILLON: ['Brouillon', 'warn'], OUVERT: ['Ouvert', 'ok'], COMPLET: ['Complet', 'warn'], TERMINE: ['Terminé', 'off'],
  PUBLIE: ['Publié', 'ok'], ARCHIVE: ['Archivé', 'off'],
  EN_ATTENTE: ['En attente', 'warn'], CONFIRMEE: ['Confirmée', 'ok'], LIVREE: ['Retirée', 'off'],
  FAIBLE: ['Faible', 'ok'], MOYENNE: ['Moyenne', 'warn'], ELEVEE: ['Élevée', 'haut'],
}
