FROM quay.io/keycloak/keycloak:26.8.2
EXPOSE 8080
COPY --chown=1000:0 start.sh /opt/keycloak/start.sh
COPY --chown=1000:0 theme /opt/keycloak/themes/refood
# Export du realm : Documentation/Keycloak/realm-refood.json
COPY --from=realm --chown=1000:0 realm-refood.json /opt/keycloak/data/import/realm-refood.json
ENTRYPOINT ["bash", "/opt/keycloak/start.sh"]
