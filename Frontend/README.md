# ReFood – Frontend (React + Vite)

## Lancer
```bash
npm install
npm run dev        # http://localhost:5173
```
Le backend doit tourner : Eureka (8761), API Gateway (9000), MS01 à MS06. CORS du gateway autorise déjà `http://localhost:5173`.
L'URL du gateway se change dans `.env` (`VITE_API_URL`).

## Structure
- `src/api/index.js` : un client par microservice (via le gateway)
- `src/components/ui.jsx` : layout, `useApi`, `Form`, `Badge`, gestion loading/erreur
- `src/constants.js` : enums et libellés, utilisateur simulé
- `src/pages/` : Home, Offers (MS01), Donations (MS04), Events (MS03), Articles (MS02), Recipes (MS05), Intelligence (MS06)

## À vérifier avec le Swagger de chaque MS
Les chemins des actions (`/donations/{id}/refuse|plan|received`, `/events/{id}/publish|cancel`, `/events/{id}/inscriptions`) et les champs de `Besoin`, `Favori`, `ProduitGardeManger` sont des hypothèses : ajustez `src/api/index.js`.
