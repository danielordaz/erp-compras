# syntax=docker/dockerfile:1

FROM nginx:stable-alpine

# Configuración propia (estáticos + endpoint de salud)
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Solo los ficheros que forman el frontal
COPY index.html /usr/share/nginx/html/
COPY proveedores.html /usr/share/nginx/html/
COPY proveedor-form.html /usr/share/nginx/html/
COPY proveedor-detalle.html /usr/share/nginx/html/
COPY pedidos.html /usr/share/nginx/html/
COPY pedido-form.html /usr/share/nginx/html/
COPY aprobaciones.html /usr/share/nginx/html/
COPY recepcion.html /usr/share/nginx/html/
COPY css/ /usr/share/nginx/html/css/
COPY js/ /usr/share/nginx/html/js/
COPY dashboard.html /usr/share/nginx/html/

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=5s --start-period=5s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
