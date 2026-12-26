# ReFood – Frontend (React + Vite)

Frontend connecté à l'API Gateway (http://localhost:9000/api) et sécurisé par Keycloak (realm `refood`, client `refood-frontend`).

## Lancer
1. Démarrer Keycloak (8180), Eureka, les microservices et la Gateway (9000).
2. `npm install` puis `npm run dev` → http://localhost:5173

## Configuration (.env)
VITE_API_URL, VITE_KEYCLOAK_URL, VITE_KEYCLOAK_REALM, VITE_KEYCLOAK_CLIENT

## Authentification
- `src/auth.js` : connexion Keycloak (PKCE), rôles et identifiant (`preferred_username`) lus dans le jeton.
- `src/api/index.js` : le jeton est ajouté automatiquement à chaque requête vers la Gateway.
- Pages publiques : accueil, offres, événements, recettes, blog (consultation sans connexion).
- Pages protégées par rôle : dashboard, dons, intelligence (`RequireRole` dans `src/App.jsx`).
- L'identifiant `username()` est envoyé comme `utilisateurId`, `auteurId`, `organisateurId`, `participantId`, `merchantId`.

## Rôles
ADMIN, COMMERCANT, ASSOCIATION, CITOYEN (menus et boutons adaptés au rôle ; le backend refait la vérification).
