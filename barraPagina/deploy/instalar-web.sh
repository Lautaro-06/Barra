#!/usr/bin/env bash
# Instala (o actualiza) la web de venta de Barra en un VPS Ubuntu/Debian: frontend, backend
# como servicio, MariaDB, nginx, certificado SSL y copia diaria de la base.
# Sigue docs/tecnico/despliegue-web.md.
#
# Uso, en el servidor (el dominio ya tiene que apuntar a la IP del servidor):
#   curl -fsSLo instalar-web.sh <URL de este archivo en GitHub, versión "Raw">
#   sudo bash instalar-web.sh
#
# Volver a correrlo actualiza la web a lo último de main. No pisa el .env, la base de datos
# ni la configuración de nginx.
#
# Las claves (Mercado Pago, SMTP, contraseña del panel) NO se piden acá: se cargan después en
# el .env del servidor. La contraseña de la base se genera sola y queda solo en ese .env.
# Al sacar el certificado se aceptan los términos de Let's Encrypt.
#
# Sin preguntas (por ejemplo para automatizar): DOMINIO=midominio.com CON_WWW=s EMAIL_SSL=yo@mail.com
set -euo pipefail

REPO_URL="${BARRA_REPO_URL:-https://github.com/Lautaro-06/Barra.git}"
RAMA="${BARRA_RAMA:-main}"
DIR="/opt/barra"
BACKEND="$DIR/barraPagina/barraWebBackend"
FRONTEND="$DIR/barraPagina/barraWeb"
ENV_FILE="$BACKEND/.env"
USUARIO="barra"
HOME_USUARIO="/var/lib/barra"
SERVICIO="barra-web"
SITIO_NGINX="/etc/nginx/sites-available/barra"
DB_NOMBRE="barra_web"
DB_USUARIO="barra"

paso() { printf '\n\033[1;33m==> %s\033[0m\n' "$*"; }
aviso() { printf '\033[1;31m%s\033[0m\n' "$*" >&2; }
como_barra() { runuser -u "$USUARIO" -- env HOME="$HOME_USUARIO" "$@"; }
leer_env() { grep -E "^$1=" "$ENV_FILE" 2>/dev/null | head -1 | cut -d= -f2- | sed -E 's/^"(.*)"$/\1/'; }

[[ $EUID -eq 0 ]] || { aviso "Correlo con sudo: sudo bash $0"; exit 1; }
command -v apt-get >/dev/null || { aviso "Este script es para Ubuntu o Debian (apt)."; exit 1; }
cd /   # el usuario $USUARIO no puede leer /root: git y npm fallan si arrancan ahí

# ---------- Datos ----------
DOMINIO="${DOMINIO:-}"
CON_WWW="${CON_WWW:-}"
EMAIL_SSL="${EMAIL_SSL:-}"
if [[ -t 0 ]]; then
    [[ -n "$DOMINIO" ]] || read -rp "Dominio de la web (por ejemplo midominio.com.ar): " DOMINIO
    [[ -n "$CON_WWW" ]] || read -rp "¿También www.${DOMINIO}? Tiene que apuntar a este servidor [s/N]: " CON_WWW
    [[ -n "$EMAIL_SSL" ]] || read -rp "Email para avisos del certificado SSL (Enter para omitir): " EMAIL_SSL
fi
DOMINIO="${DOMINIO#http://}"; DOMINIO="${DOMINIO#https://}"; DOMINIO="${DOMINIO%%/*}"; DOMINIO="${DOMINIO,,}"
if [[ ! "$DOMINIO" =~ ^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$ ]]; then
    aviso "Dominio inválido: '${DOMINIO}'"
    exit 1
fi
NOMBRES="$DOMINIO"
if [[ "${CON_WWW,,}" == s* ]]; then NOMBRES="$DOMINIO www.$DOMINIO"; fi

# ---------- Paquetes ----------
paso "Instalando paquetes (git, nginx, base de datos, certbot)"
export DEBIAN_FRONTEND=noninteractive
apt-get update -q
PAQUETES=(git curl ca-certificates openssl nginx certbot python3-certbot-nginx)
if ! command -v mariadbd >/dev/null 2>&1 && ! command -v mysqld >/dev/null 2>&1; then
    PAQUETES+=(mariadb-server)
fi
apt-get install -y -q "${PAQUETES[@]}"
systemctl enable --now mariadb 2>/dev/null || systemctl enable --now mysql

NODE_MAYOR="$(node -v 2>/dev/null | sed -E 's/^v([0-9]+).*/\1/' || true)"
if [[ -z "$NODE_MAYOR" || "$NODE_MAYOR" -lt 18 ]]; then
    paso "Instalando Node.js 22 (NodeSource)"
    curl -fsSL https://deb.nodesource.com/setup_22.x | bash -
    apt-get install -y -q nodejs
fi
NODE_BIN="$(command -v node)"
echo "Node $(node -v)"

# ---------- Usuario y código ----------
id -u "$USUARIO" >/dev/null 2>&1 \
    || useradd --system --create-home --home-dir "$HOME_USUARIO" --shell /usr/sbin/nologin "$USUARIO"

paso "Bajando el código ($RAMA)"
if [[ -d "$DIR/.git" ]]; then
    como_barra git -C "$DIR" fetch -q --depth 1 origin "$RAMA"
    como_barra git -C "$DIR" reset -q --hard FETCH_HEAD
else
    install -d -o "$USUARIO" -g "$USUARIO" "$DIR"
    como_barra git clone -q --depth 1 --branch "$RAMA" "$REPO_URL" "$DIR"
fi
como_barra git -C "$DIR" log -1 --format='Versión del código: %h %s'

# ---------- Base de datos ----------
paso "Base de datos ($DB_NOMBRE)"
mysql -e "CREATE DATABASE IF NOT EXISTS $DB_NOMBRE CHARACTER SET utf8mb4;"
DB_PASS="$(leer_env DB_PASSWORD || true)"
if [[ -z "$DB_PASS" ]]; then
    DB_PASS="$(openssl rand -hex 24)"
    mysql <<SQL
CREATE USER IF NOT EXISTS '$DB_USUARIO'@'localhost' IDENTIFIED BY '$DB_PASS';
ALTER USER '$DB_USUARIO'@'localhost' IDENTIFIED BY '$DB_PASS';
GRANT ALL ON $DB_NOMBRE.* TO '$DB_USUARIO'@'localhost';
FLUSH PRIVILEGES;
SQL
    echo "Usuario '$DB_USUARIO' creado con una contraseña nueva (queda en el .env)."
fi

# ---------- .env ----------
if [[ ! -f "$ENV_FILE" ]]; then
    paso "Creando $ENV_FILE"
    (
        umask 077
        cat > "$ENV_FILE" <<EOF
# Configuración del backend de la web de Barra. Ver docs/tecnico/despliegue-web.md
# Después de cambiar algo: sudo systemctl restart $SERVICIO
PORT=4000
PUBLIC_URL=https://$DOMINIO
DOWNLOAD_URL=https://$DOMINIO/descargar

DB_HOST=localhost
DB_PORT=3306
DB_USER=$DB_USUARIO
DB_PASSWORD=$DB_PASS
DB_NAME=$DB_NOMBRE

# Mercado Pago: access token de PRODUCCIÓN y clave secreta del webhook.
# Webhook en el panel de Mercado Pago: https://$DOMINIO/api/pagos/webhook (evento "Pagos").
# Sin MP_WEBHOOK_SECRET se aceptan webhooks sin validar la firma.
MP_ACCESS_TOKEN=
MP_WEBHOOK_SECRET=

# Mail para mandar las licencias. Sin SMTP_HOST los mails (con la licencia) quedan en el log.
# SMTP_SECURE=true solo para el puerto 465. En Gmail, SMTP_PASS es una contraseña de aplicación.
SMTP_HOST=
SMTP_PORT=587
SMTP_SECURE=false
SMTP_USER=
SMTP_PASS=
SMTP_FROM="Barra <no-reply@$DOMINIO>"

# Panel /admin. Con la contraseña vacía el panel queda cerrado. No uses ":" en la contraseña.
ADMIN_USER=admin
ADMIN_PASSWORD=
EOF
    )
elif ! grep -qE '^DB_PASSWORD=.+' "$ENV_FILE"; then
    sed -i -E "s|^DB_PASSWORD=.*|DB_PASSWORD=$DB_PASS|" "$ENV_FILE"
    grep -q '^DB_PASSWORD=' "$ENV_FILE" || echo "DB_PASSWORD=$DB_PASS" >> "$ENV_FILE"
fi
chown "$USUARIO:$USUARIO" "$ENV_FILE"
chmod 600 "$ENV_FILE"

# ---------- Dependencias y compilación ----------
paso "Instalando dependencias del backend"
(cd "$BACKEND" && como_barra npm ci --omit=dev --no-audit --no-fund)

paso "Compilando el frontend"
(cd "$FRONTEND" && como_barra npm ci --no-audit --no-fund && como_barra env VITE_API_URL=/api npm run build)

# ---------- Servicio ----------
paso "Servicio $SERVICIO"
cat > "/etc/systemd/system/$SERVICIO.service" <<EOF
[Unit]
Description=Barra - backend de la web de venta
After=network.target mariadb.service mysql.service

[Service]
WorkingDirectory=$BACKEND
ExecStart=$NODE_BIN src/app.js
Restart=always
User=$USUARIO
Environment=NODE_ENV=production

[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload
systemctl enable "$SERVICIO" >/dev/null 2>&1
systemctl restart "$SERVICIO"
for _ in $(seq 1 30); do
    curl -fsS http://127.0.0.1:4000/api/health >/dev/null 2>&1 && break
    sleep 1
done
if ! curl -fsS http://127.0.0.1:4000/api/health >/dev/null 2>&1; then
    aviso "El backend no arrancó. Mirá el error con: journalctl -u $SERVICIO -n 50 --no-pager"
    exit 1
fi
echo "Backend OK en el puerto 4000"

# ---------- nginx ----------
paso "nginx"
if [[ -f "$SITIO_NGINX" ]]; then
    echo "Ya existe $SITIO_NGINX: no se toca (puede tener el certificado configurado)."
else
    # [::]:80 solo si el servidor tiene IPv6 (si no, nginx no arranca)
    LISTEN_V6=""
    [[ -f /proc/net/if_inet6 ]] && LISTEN_V6="listen [::]:80;"
    cat > "$SITIO_NGINX" <<EOF
server {
    listen 80;
    $LISTEN_V6
    server_name $NOMBRES;
    root $FRONTEND/dist;

    # React Router: cualquier ruta que no sea un archivo vuelve a index.html
    location / {
        try_files \$uri /index.html;
    }

    # index.html sin caché (así se ve enseguida una versión nueva); los assets llevan hash
    location = /index.html {
        add_header Cache-Control "no-cache";
    }
    location /assets/ {
        expires 1y;
        add_header Cache-Control "public, immutable";
    }

    # Archivos incluidos en la web (respaldo si GitHub no responde)
    location /downloads/ {
        autoindex on;
    }

    # Backend
    location /api/ {
        proxy_pass http://127.0.0.1:4000;
        proxy_set_header Host \$host;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}
EOF
    ln -sf "$SITIO_NGINX" /etc/nginx/sites-enabled/barra
    rm -f /etc/nginx/sites-enabled/default
fi
nginx -t
systemctl reload nginx 2>/dev/null || systemctl restart nginx

if command -v ufw >/dev/null && ufw status | grep -q "Status: active"; then
    ufw allow 'Nginx Full' >/dev/null
fi

# ---------- Certificado ----------
SSL_OK=1
if [[ ! -d "/etc/letsencrypt/live/$DOMINIO" ]]; then
    paso "Certificado SSL (Let's Encrypt)"
    ARGS=(--nginx --non-interactive --agree-tos --redirect)
    for n in $NOMBRES; do ARGS+=(-d "$n"); done
    if [[ -n "$EMAIL_SSL" ]]; then ARGS+=(-m "$EMAIL_SSL"); else ARGS+=(--register-unsafely-without-email); fi
    if ! certbot "${ARGS[@]}"; then
        SSL_OK=0
        aviso "No se pudo sacar el certificado. Revisá que $NOMBRES apunte a la IP de este servidor y"
        aviso "que el puerto 80 esté abierto. Después corré: sudo certbot --nginx -d $DOMINIO --redirect"
    fi
fi

# ---------- Copia diaria de la base ----------
cat > /etc/cron.d/barra-web-backup <<'EOF'
# Copia diaria de la base de la web de Barra a las 4 AM; se conservan 14 días.
# umask 077: las copias tienen datos de compradores, solo las lee root.
0 4 * * * root umask 077 && mysqldump barra_web | gzip > /var/backups/barra_web_$(date +\%F).sql.gz && find /var/backups -name 'barra_web_*.sql.gz' -mtime +14 -delete
EOF
chmod 644 /etc/cron.d/barra-web-backup

# ---------- Verificación ----------
paso "Verificando"
for ruta in /api/health /descargar; do
    if curl -fsS -o /dev/null -H "Host: $DOMINIO" "http://127.0.0.1$ruta"; then
        echo "nginx -> $ruta OK"
    else
        aviso "nginx no responde bien en $ruta. Mirá: sudo tail -n 30 /var/log/nginx/error.log"
    fi
done

ESQUEMA=https
[[ $SSL_OK -eq 1 ]] || ESQUEMA=http
FALTAN=()
for v in MP_ACCESS_TOKEN MP_WEBHOOK_SECRET SMTP_HOST SMTP_USER SMTP_PASS ADMIN_PASSWORD; do
    [[ -n "$(leer_env "$v" || true)" ]] || FALTAN+=("$v")
done

cat <<EOF

$(printf '\033[1;32m')Listo: $ESQUEMA://$DOMINIO$(printf '\033[0m')

EOF
if ((${#FALTAN[@]})); then
    cat <<EOF
Falta cargar en el .env: ${FALTAN[*]}
  1. sudo nano $ENV_FILE
  2. sudo systemctl restart $SERVICIO
Mientras no haya SMTP, las licencias quedan escritas en el log del servidor: no anuncies la web todavía.

EOF
fi
cat <<EOF
Webhook de Mercado Pago:  https://$DOMINIO/api/pagos/webhook  (evento "Pagos")
Ver el log del backend:   journalctl -u $SERVICIO -f
Actualizar la web:        sudo bash $0
Copias de la base:        /var/backups/barra_web_*.sql.gz (conviene copiarlas también fuera del servidor)
EOF
if ! command -v ufw >/dev/null || ! ufw status | grep -q "Status: active"; then
    cat <<EOF

Firewall: el backend escucha en el puerto 4000 de todas las interfaces. Si tu proveedor no tiene
firewall propio, abrí solo SSH y la web. Si tu SSH no usa el puerto 22, cambiá OpenSSH por tu puerto:
  sudo ufw allow OpenSSH && sudo ufw allow 'Nginx Full' && sudo ufw enable
EOF
fi
