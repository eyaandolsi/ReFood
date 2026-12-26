import Keycloak from 'keycloak-js'

// Une seule instance Keycloak pour toute l'application
export const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'refood',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT || 'refood-frontend',
})

const ROLES = ['ADMIN', 'COMMERCANT', 'ASSOCIATION', 'CITOYEN']

// check-sso : les pages publiques restent accessibles sans connexion
export const initAuth = () =>
  keycloak.init({
    onLoad: 'check-sso',
    silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
    pkceMethod: 'S256',
    checkLoginIframe: false,
  })

export const isLoggedIn = () => !!keycloak.authenticated
// Identifiant utilisateur attendu par le backend (utilisateurId, auteurId, organisateurId, participantId, merchantId)
export const username = () => keycloak.tokenParsed?.preferred_username
export const roles = () => keycloak.tokenParsed?.realm_access?.roles ?? []
export const mainRole = () => ROLES.find((r) => roles().includes(r)) ?? null
export const hasRole = (...rs) => rs.some((r) => roles().includes(r))
export const login = () => keycloak.login()
export const logout = () => keycloak.logout({ redirectUri: window.location.origin })
