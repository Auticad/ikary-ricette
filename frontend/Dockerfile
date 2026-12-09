# ---------------------------------------------------------------
# STAGE 1 - Build React con Vite
# node:24 soddisfa react-router 8 (Node >= 22.22) e Vite 8
# ---------------------------------------------------------------
FROM node:24-alpine AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

# Vite "cuoce" le variabili VITE_* nel bundle al momento della build.
# "/api" = stessa origine del frontend: Nginx inoltra al backend (vedi nginx.conf), niente CORS.
ARG VITE_API_URL=/api
ENV VITE_API_URL=$VITE_API_URL
RUN npm run build

# ---------------------------------------------------------------
# STAGE 2 - Serve i file statici con Nginx
# ---------------------------------------------------------------
FROM nginx:1.29-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
