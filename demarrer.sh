#!/bin/bash
# Construit et lance tout ReFood, attend chaque service et ajoute des catégories d'offres si la base est vide.
# Équivalent à la main : cd Backend && ./mvnw clean install -DskipTests && docker compose up -d --build     Arrêt : docker compose stop
cd "$(dirname "$0")" || exit 1
export PATH="$PATH:/usr/local/bin:/opt/homebrew/bin:$HOME/.docker/bin"
export COMPOSE_FILE=Backend/docker-compose.yml
export BUILDX_NO_DEFAULT_ATTESTATIONS=1   # ne recrée pas les conteneurs inchangés
API=http://localhost:9000/api
KC=http://localhost:8180/realms/refood/protocol/openid-connect/token

docker info >/dev/null 2>&1 || { echo "Docker n'est pas disponible : ouvre Docker Desktop puis relance."; exit 1; }
echo "Création des .jar (mvn clean install)"
(cd Backend && sh ./mvnw -B -ntp -q clean install -Dmaven.test.skip=true) || { echo "ÉCHEC de la compilation Maven (Java 17 ou plus requis)"; exit 1; }
docker compose up -d --build --quiet-pull --remove-orphans || { echo "ÉCHEC du lancement (voir ci-dessus)"; exit 1; }

code() { curl -s -o /dev/null -w '%{http_code}' -m 15 "$@"; }
attendre() { # nom, code attendu, arguments curl...
  nom=$1; voulu=$2; shift 2; printf 'Attente de %s ' "$nom"
  for i in $(seq 1 80); do
    [ "$(code "$@")" = "$voulu" ] && { echo " OK"; return 0; }
    printf '.'; sleep 5
  done
  echo " ÉCHEC : docker compose logs $nom"; exit 1
}
attendre keycloak 200 http://localhost:8180/realms/refood
ADMIN=$(curl -s "$KC" -d grant_type=password -d client_id=refood-frontend -d username=adminrefood -d password=refood123 | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
[ -n "$ADMIN" ] || { echo "ÉCHEC : Keycloak n'a pas délivré de jeton"; exit 1; }
AUTH="Authorization: Bearer $ADMIN"
attendre console-keycloak 200 http://localhost:8180/realms/master/protocol/openid-connect/token -d grant_type=password -d client_id=admin-cli -d username=admin -d password=admin
attendre ms01-offers 200 $API/offres
attendre ms02-articles 200 $API/articles
attendre ms03-events 200 $API/events
attendre ms04-donations 200 -H "$AUTH" $API/associations
attendre ms05-recipes 200 $API/recettes
attendre ms06-intelligence 200 -H "$AUTH" $API/recommendations/all
attendre frontend 200 http://localhost:5173

# Base vide : données de départ pour la démonstration
creer() { curl -s -X POST "$API$1" -H "$AUTH" -H 'Content-Type: application/json' -d "$2"; }
id() { tr -d '\n' | sed -e ':a' -e 's/\(.\){[^{}]*}/\1null/' -e 'ta' | sed -n 's/.*"id":\([0-9]*\).*/\1/p'; }
if ! curl -s $API/offres/categories | grep -q '"nom"'; then
  echo "Ajout des données de démonstration"
  for c in "Boulangerie" "Fruits et légumes" "Produits laitiers"; do
    creer /offres/categories "{\"nom\":\"$c\",\"description\":\"$c\"}" >/dev/null
  done
  creer /offres '{"titre":"Panier de légumes de saison","description":"Tomates, courgettes et carottes du jour","quantite":15,"dateExpiration":"2027-02-15T20:00:00","typeOffre":"OFFRE_GRATUITE","statutOffre":"DISPONIBLE","categorieId":2}' >/dev/null
  as=$(creer /associations '{"nom":"Association Solidarité","adresse":"Tunis","telephone":"20123456"}' | id)
  curl -s -o /dev/null -X PATCH "$API/associations/$as/verify" -H "$AUTH"
  creer /needs "{\"associationId\":$as,\"categorie\":\"Boulangerie\",\"quantite\":10,\"urgence\":\"MOYENNE\",\"dateLimite\":\"2027-02-28\"}" >/dev/null
  ev=$(creer /events "{\"titre\":\"Collecte solidaire\",\"type\":\"COLLECTE\",\"associationId\":$as,\"description\":\"Collecte de denrées\",\"lieu\":\"Tunis\",\"dateDebut\":\"2027-02-15T09:00:00\",\"dateFin\":\"2027-02-15T12:00:00\",\"capacite\":30,\"organisateurId\":\"association1\"}" | id)
  curl -s -o /dev/null -X PATCH "$API/events/$ev/publish" -H "$AUTH"
  ar=$(creer /articles '{"titre":"Cinq gestes contre le gaspillage","contenu":"Planifier ses repas, ranger le plus ancien devant, cuisiner les restes, congeler à temps et donner les surplus.","categorieId":1,"auteurId":"adminrefood"}' | id)
  curl -s -o /dev/null -X PATCH "$API/articles/$ar/publish" -H "$AUTH"
  ing=$(creer /ingredients '{"nom":"Tomate","categorie":"Légume"}' | id)
  creer /recettes "{\"titre\":\"Soupe de légumes\",\"instructions\":\"Couper les légumes, cuire trente minutes dans un bouillon, puis mixer.\",\"tempsPreparation\":30,\"difficulte\":\"FACILE\",\"ingredients\":[{\"ingredient\":{\"id\":$ing},\"quantite\":4,\"unite\":\"pièce\"}]}" >/dev/null
fi
cat <<F

ReFood est prêt.
  Application : http://localhost:5173
  Swagger     : http://localhost:9000/swagger-ui.html
  Eureka      : http://localhost:8761
  Keycloak    : http://localhost:8180    RabbitMQ : http://localhost:15672
  Comptes de test : voir README.md
F
