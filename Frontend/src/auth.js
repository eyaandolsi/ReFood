import Keycloak from 'keycloak-js'

// Une seule instance Keycloak pour toute l'application
export const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'refood',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT || 'refood-frontend',
})

const ROLES = ['ADMIN', 'COMMERCANT', 'ASSOCIATION', 'CITOYEN']
const CONTROLE_SESSION = 10_000 // toutes les 10 secondes

// check-sso : les pages publiques restent accessibles sans connexion
export const initAuth = async () => {
  await keycloak.init({
    onLoad: 'check-sso',
    silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
    pkceMethod: 'S256',
    checkLoginIframe: false,
  })
  if (keycloak.authenticated) surveillerSession()
}

// Contrôle régulier de la session :
// 1. on demande un nouveau jeton. Si l'admin a fermé la session ou désactivé le compte, Keycloak refuse,
//    keycloak-js efface les jetons et appelle onAuthLogout ;
// 2. changer un mot de passe ne ferme PAS les sessions dans Keycloak. On compare donc la date du mot de passe
//    avec celle de la connexion : s'il est plus récent, on déconnecte.
// Une simple coupure réseau ne déconnecte pas : on réessaie au contrôle suivant.
const SESSION_FERMEE = `${window.location.origin}/?session=fermee`

async function motDePasseChange() {
  const r = await fetch(`${keycloak.authServerUrl}/realms/${keycloak.realm}/account/credentials?type=password`, {
    headers: { Authorization: `Bearer ${keycloak.token}`, Accept: 'application/json' },
  })
  if (!r.ok) return false
  const date = (await r.json())[0]?.userCredentialMetadatas?.[0]?.credential?.createdDate
  return date > (keycloak.tokenParsed.auth_time + 1) * 1000 // auth_time est arrondi à la seconde
}

function surveillerSession() {
  keycloak.onAuthLogout = () => window.location.replace(SESSION_FERMEE)
  const controler = async () => {
    try {
      await keycloak.updateToken(-1)
      if (await motDePasseChange()) {
        keycloak.onAuthLogout = null // la déconnexion ci-dessous ramène déjà à l'accueil
        keycloak.logout({ redirectUri: SESSION_FERMEE })
      }
    } catch { /* réseau coupé, ou session fermée (déjà gérée par onAuthLogout) */ }
  }
  controler()
  setInterval(controler, CONTROLE_SESSION)
  // Un onglet en arrière-plan est ralenti par le navigateur : on contrôle aussi dès qu'il revient à l'écran
  document.addEventListener('visibilitychange', () => { if (!document.hidden) controler() })
}

export const isLoggedIn = () => !!keycloak.authenticated
// Identifiant utilisateur attendu par le backend (utilisateurId, auteurId, organisateurId, participantId, merchantId)
export const username = () => keycloak.tokenParsed?.preferred_username
export const profile = () => ({ nom: keycloak.tokenParsed?.name || username(), email: keycloak.tokenParsed?.email })
export const roles = () => keycloak.tokenParsed?.realm_access?.roles ?? []
export const mainRole = () => ROLES.find((r) => roles().includes(r)) ?? null
export const hasRole = (...rs) => rs.some((r) => roles().includes(r))
export const login = () => keycloak.login()
export const register = () => keycloak.register({ redirectUri: `${window.location.origin}/?bienvenue=1` })
// Page Keycloak de changement de mot de passe, puis retour sur le site
export const changePassword = () => keycloak.login({ action: 'UPDATE_PASSWORD' })
export const logout = () => keycloak.logout({ redirectUri: window.location.origin })
