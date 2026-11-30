# Web estática de MACE servida con Caddy. Railway construye esta imagen con la carpeta /web
# como raíz del servicio y pasa el puerto en la variable PORT.
FROM caddy:2.11-alpine

COPY Caddyfile /etc/caddy/Caddyfile
COPY site /srv

# La imagen oficial arranca con: caddy run --config /etc/caddy/Caddyfile --adapter caddyfile
