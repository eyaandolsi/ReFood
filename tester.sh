#!/bin/bash
# Lance ReFood puis vérifie tout : Eureka, collection Postman, RabbitMQ -> MongoDB, panne d'un service.
# Crée des données de test dans les bases locales.
cd "$(dirname "$0")" || exit 1
export PATH="$PATH:/usr/local/bin:/opt/homebrew/bin:$HOME/.docker/bin"
export COMPOSE_FILE=Backend/docker-compose.yml
bash ./demarrer.sh || exit 1
API=http://localhost:9000/api; ko=0
resultat() { if [ "$1" = 1 ]; then echo "  OK    $2"; else echo "  ÉCHEC $2"; ko=$((ko+1)); fi; }

echo; echo "== Eureka"
apps=$(curl -s -H 'Accept: application/json' http://localhost:8761/eureka/apps)
for s in API-GATEWAY MS01-OFFERS MS02-ARTICLES MS03-EVENTS MS04-DONATIONS MS05-RECIPES MS06-INTELLIGENCE; do
  [[ "$apps" == *"\"name\":\"$s\""* ]] && r=1 || r=0; resultat $r "$s enregistré"
done

compter() { docker compose exec -T mongo mongosh --quiet refood_intelligence --eval 'db.history_records.countDocuments()' 2>/dev/null | tr -dc 0-9; }
avant=$(compter)
echo; echo "== Collection Postman (rôles, règles métier, OpenFeign, Swagger)"
docker run --rm --network refood_refood -v "$PWD/Documentation/Postman:/c:ro" node:22-alpine \
  npx -y newman@6 run /c/ReFood.postman_collection.json --color off --reporter-cli-no-banner --timeout-request 30000 \
  --env-var base_url=http://api-gateway:9000 --env-var kc_url=http://keycloak:8080 \
  --env-var ms04_url=http://ms04-donations:8084 --env-var ms05_url=http://ms05-recipes:8085 --env-var ms06_url=http://ms06-intelligence:8086
[ $? = 0 ] && r=1 || r=0; resultat $r "collection Postman"

echo; echo "== RabbitMQ -> MS06 -> MongoDB"
sleep 3; apres=$(compter)
[ "${apres:-0}" -gt "${avant:-0}" ] && r=1 || r=0; resultat $r "événements reçus par MS06 : $avant -> $apres"

echo; echo "== Panne : MS01 arrêté"
for i in 1 2 3 4 5; do   # Keycloak peut être lent juste après la collection
  T=$(curl -s -m 30 http://localhost:8180/realms/refood/protocol/openid-connect/token -d grant_type=password -d client_id=refood-frontend -d username=adminrefood -d password=refood123 | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
  [ -n "$T" ] && break; sleep 5
done
A="Authorization: Bearer $T"; J='Content-Type: application/json'
# association vérifiée, pour arriver jusqu'à l'appel de MS01
as=$(curl -s -X POST $API/associations -H "$A" -H "$J" -d "{\"nom\":\"Panne $(date +%s)\",\"telephone\":\"20123456\"}" | sed -n 's/.*"id":\([0-9]*\).*/\1/p')
curl -s -o /dev/null -X PATCH $API/associations/$as/verify -H "$A"
docker compose stop ms01-offers >/dev/null 2>&1
c=$(curl -s -m 30 -o /tmp/panne.json -w '%{http_code}' -X POST $API/donations -H "$A" -H "$J" -d "{\"offreId\":1,\"associationId\":$as,\"quantite\":1}")
[ "$c" = 503 ] && r=1 || r=0; resultat $r "MS04 répond proprement quand MS01 est arrêté ($c) $(cut -c1-200 /tmp/panne.json)"
c=$(curl -s -m 30 -o /dev/null -w '%{http_code}' $API/offres); [ "$c" = 503 ] && r=1 || r=0; resultat $r "la Gateway répond 503 pour les offres ($c)"
c=$(curl -s -m 30 -o /dev/null -w '%{http_code}' $API/recettes); [ "$c" = 200 ] && r=1 || r=0; resultat $r "MS05 reste disponible ($c)"
docker compose start ms01-offers >/dev/null 2>&1
for i in $(seq 1 40); do c=$(curl -s -m 10 -o /dev/null -w '%{http_code}' $API/offres); [ "$c" = 200 ] && break; sleep 5; done
[ "$c" = 200 ] && r=1 || r=0; resultat $r "MS01 redémarré, offres à nouveau servies ($c)"

echo; [ $ko = 0 ] && echo "BILAN : tout est OK" || echo "BILAN : $ko contrôle(s) en échec"
exit $ko
