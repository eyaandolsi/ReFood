# ReFood : Moins de gaspillage, plus de solidarité

> Projet Applications Web Distribuées, architecture microservices | Équipe **Five Core** | Classe `4DASI9` | Version **v2.0** (validation finale)

ReFood connecte les **commerçants** qui ont des invendus, les **citoyens** et les **associations** : offres gratuites ou payantes, dons, événements solidaires, recettes anti-gaspillage, blog et prévisions de surplus.

## Lancer le projet

**Prérequis :** Docker Desktop (4 Go de mémoire au minimum, 6 Go conseillés) et Java 17 ou plus. Maven est téléchargé par `mvnw` ; Node n'est pas nécessaire.

```bash
git clone https://github.com/eyaandolsi/ReFood.git
cd ReFood/Backend
./mvnw clean install -DskipTests     # crée un .jar par microservice dans target/
docker compose up -d --build         # construit les images et lance les conteneurs
```

Le premier lancement télécharge les dépendances et les images (une dizaine de minutes ou plus selon la connexion). Les services répondent ensuite 1 à 3 minutes après le démarrage.

| Commande | Effet |
|---|---|
| `./demarrer.sh` | Lance tout, attend que chaque service réponde et ajoute des données de démonstration si la base est vide |
| `./publier.sh` | Pousse les images sur Docker Hub (après `docker login`) |
| `./tester.sh` | Lance puis vérifie tout : Eureka, collection Postman, RabbitMQ, panne d'un service |
| `docker compose --profile monitoring up -d` (dans `Backend/`) | Ajoute Prometheus et Grafana |
| `docker compose stop` (dans `Backend/`) | Arrête sans perdre les données |

## Adresses

| Élément | Adresse | Accès |
|---|---|---|
| Application | http://localhost:5173 | comptes ci-dessous |
| API Gateway | http://localhost:9000/api/... | jeton Keycloak |
| Swagger de tous les services | http://localhost:9000/swagger-ui.html | bouton « Authorize » pour le jeton |
| Eureka | http://localhost:8761 | |
| Keycloak | http://localhost:8180 | `admin` / `admin` |
| RabbitMQ | http://localhost:15672 | `guest` / `guest` |
| Prometheus / Grafana | http://localhost:9090 / http://localhost:3000 | `admin` / `admin` |
| MySQL / MongoDB | `localhost:3307` / `localhost:27018` | `refood` / `refood` (MySQL) |

MS01 à MS06 écoutent sur les ports 8081 à 8086. Le front-end n'y accède jamais directement.

## Comptes de test

Mot de passe commun : `refood123` (valeurs de test, réservées au développement local).

| Compte | Rôle | Peut notamment |
|---|---|---|
| `adminrefood` | ADMIN | tout, dont catégories, articles, recettes, vérification des associations |
| `commercant1` | COMMERCANT | gérer des offres, accepter ou refuser un don, vendre une recette, voir les prévisions |
| `association1` | ASSOCIATION | déclarer un besoin, demander un don, organiser un événement |
| `citoyen1` | CITOYEN | commander, commenter, s'inscrire, gérer favoris et garde-manger |

## Architecture

![Architecture finale](Documentation/Diagrams/Architecture%20finale%20v2.0.png)

| Service | Responsabilité | Base | Responsable |
|---|---|---|---|
| MS01 `ms01-offers` | Offres, catégories, commandes, paiements | MySQL `refood_offers` | Eya Andolsi |
| MS02 `ms02-articles` | Articles, commentaires, likes | H2 (volume) | Mayssa Ferjani |
| MS03 `ms03-events` | Événements et inscriptions | H2 (volume) | Rayen Gmati |
| MS04 `ms04-donations` | Associations, besoins, dons | MySQL `refood_donations` | Abrar Abidi |
| MS05 `ms05-recipes` | Recettes, ingrédients, favoris, garde-manger | MySQL `refood_recipes` | Aya Chagra |
| MS06 `ms06-intelligence` + `ml-service` | Prévisions et recommandations (FastAPI, scikit-learn), service partagé | MongoDB | Toute l'équipe |

### Communication

- **Synchrone (OpenFeign, par nom de service via Eureka)**, avec relais du jeton :
  - MS03 → MS04 : l'association organisatrice existe et est vérifiée ;
  - MS04 → MS01 : consulter, réserver, libérer une offre ;
  - MS05 → MS01 : créer une offre à partir d'une recette ;
  - MS06 → MS04 : lister les associations à recommander.
- **Asynchrone (RabbitMQ)** : MS01 à MS05 publient leurs événements dans 10 files ; MS06 les consomme et alimente son historique MongoDB.
- **Panne d'un service** : délai de connexion de 2 s, puis **503** avec un message clair (MS03, MS04, MS05, Gateway). MS06 se replie sur ses données locales.

### Valeur ajoutée de chaque microservice

| Service | Route | Règle |
|---|---|---|
| MS01 | `GET /offres/a-sauver?jours=2` | Offres disponibles qui expirent bientôt. Une tâche planifiée passe chaque minute les offres dépassées à `EXPIREE` |
| MS01 | `POST /offres/{id}/commander?quantite=2` | Un citoyen commande une offre payante : montant calculé par le serveur, stock mis à jour. Suivi avec `GET /commandes/miennes` et `PATCH /commandes/{id}/statut` |
| MS02 | `GET /articles/populaires?limite=3` | Articles publiés les plus aimés, et temps de lecture calculé à 200 mots par minute |
| MS03 | `GET /events/{id}/liste-attente` | Événement complet : inscription `EN_ATTENTE`. Au premier désistement, le premier de la liste passe `INSCRIT` |
| MS04 | `GET /associations/{id}/impact`, `GET /associations/annuaire` (public) | Dons reçus, quantité sauvée et CO2 évité (estimation : 2,5 kg par kg, d'après FAO, *Food Wastage Footprint*, 2013) |
| MS05 | `GET /recettes/{id}/liste-courses?utilisateurId=…` | Ingrédients absents du garde-manger, et produits à finir vite |
| MS06 | `GET /predictions/surplus/alertes?merchantId=…`, `GET /predictions/historique?merchantId=…` | Régression linéaire sur 8 semaines, explication en une phrase, alerte si le surplus prévu est élevé |

### Données de démonstration

Au premier démarrage, chaque microservice ajoute ses données (`config/DataInitializer.java`) si elles n'existent pas encore : relancer ne crée pas de doublon. Tout est fictif. L'historique de MS06 porte la marque `demo: true`. Les photos sont libres de droits : voir [`CREDITS.md`](Frontend/public/images/CREDITS.md).

### Sécurité

Keycloak (realm `refood`, client public `refood-frontend`, PKCE) délivre un JWT. La Gateway vérifie le jeton, puis chaque microservice le revérifie et applique les rôles avec `@PreAuthorize`. Sans jeton : **401**. Mauvais rôle : **403**. Les consultations d'offres, d'articles, d'événements et de recettes sont publiques.

**Inscription** : bouton « S'inscrire » du site. Le compte est créé dans Keycloak avec le rôle `CITOYEN` (rôle par défaut du realm). Seul l'admin donne `COMMERCANT` ou `ASSOCIATION` (Users > Role mapping).

**Fermeture de session** ([`auth.js`](Frontend/src/auth.js)) : toutes les 10 secondes, le site demande un nouveau jeton et compare la date du mot de passe avec celle de la connexion. Il se déconnecte si l'admin ferme la session, désactive le compte, ou si le mot de passe a changé. Le jeton d'accès dure 5 minutes : un jeton volé devient vite inutilisable.

Le realm est importé automatiquement au premier démarrage, puis conservé dans le volume `keycloak_data`, depuis [`Documentation/Keycloak/realm-refood.json`](Documentation/Keycloak/realm-refood.json).

## Docker

- **Un `Dockerfile` à la racine de chaque microservice** (`FROM`, `EXPOSE`, `ADD target/....jar`, `ENTRYPOINT`), par exemple [`Backend/MS03/Dockerfile`](Backend/MS03/Dockerfile). Construire une seule image : `cd Backend/MS03 && docker build -t ms03 .`
- **[`docker-compose.yml`](Backend/docker-compose.yml)** : `build`, `image`, `container_name`, `ports`, `depends_on`, volumes, réseau et healthchecks de tous les conteneurs.
- **Docker Hub** : les images s'appellent `<compte>/refood-<service>:1.0`. `./publier.sh` les pousse pour Intel/AMD (Apple Silicon en plus avec `PLATEFORMES=linux/amd64,linux/arm64`) ; `DOCKERHUB_USER=moncompte` change de compte.
- **Cloud (KillerCoda)** : [`docker-compose.hub.yml`](Backend/docker-compose.hub.yml) n'utilise que des images déjà poussées, sans `build`. Sur la machine gratuite (1,9 Go), [`killercoda.sh`](Backend/killercoda.sh) vérifie les six microservices par petits groupes, ou en lance un seul :

  ```bash
  curl -sO https://raw.githubusercontent.com/eyaandolsi/ReFood/main/Backend/killercoda.sh
  bash killercoda.sh               # les six, environ 10 minutes
  bash killercoda.sh ms03-events   # un seul, laissé ouvert
  ```

## Tests

- **Postman** : importer [`ReFood.postman_collection.json`](Documentation/Postman/ReFood.postman_collection.json) et lancer toute la collection (201 requêtes, 4 rôles, cas d'erreur et valeurs ajoutées compris).
- **Automatique** : `./tester.sh`.
- **CI** : GitHub Actions compile le backend et le front-end puis construit les images à chaque push ([`ci.yml`](.github/workflows/ci.yml)).

## Écarts par rapport à la validation 1

| Prévu | Réalisé | Raison |
|---|---|---|
| Rôle `CLIENT` | Rôle `CITOYEN` | Vocabulaire du projet : la personne participe aussi aux événements et au blog |
| Chemins en anglais (`/offers`, `/recipes`, `/pantry`) | `/offres`, `/recettes`, `/garde-manger` | Alignement sur les entités du code |
| Jeton vérifié à la Gateway | Vérifié à la Gateway **et** dans chaque microservice | Un appel direct à un service ne contourne pas la sécurité |
| Articles rédigés par tous | Rédaction réservée à ADMIN, commentaires et likes ouverts aux connectés | Modération du contenu |
| | MS05 → MS01 ajouté | Mettre une recette en vente crée une offre |
| | MS01 gère aussi commandes et paiements | Suivre les offres payantes |
| MS02 et MS03 en H2 mémoire | H2 dans un volume Docker | Les données survivent aux redémarrages |

## Limites connues

- Le modèle de prévision est entraîné sur des données d'exemple : il illustre l'intégration, pas une précision réelle.
- Une offre passe à « Réservée » dès le premier don accepté, même s'il reste du stock.
- Sur le tableau de bord, le graphique « Surplus publiés par semaine » affiche des données d'exemple.

## Documentation

- [`Documentation/Diagrams/`](Documentation/Diagrams/) : architecture finale, séquences ([don](Documentation/Diagrams/sequence-don.png), [événement](Documentation/Diagrams/sequence-evenement.png), [sécurité et panne](Documentation/Diagrams/sequence-securite-panne.png)), classes
- [`Documentation/Presentation/`](Documentation/Presentation/) : support de soutenance
- [`Documentation/Rapport Technique/`](Documentation/Rapport%20Technique/) : rapport technique
