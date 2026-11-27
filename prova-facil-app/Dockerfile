FROM node:22-alpine AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --legacy-peer-deps

COPY angular.json tsconfig*.json tailwind.config.js ./
COPY public ./public
COPY src ./src
RUN npm run build -- --configuration production,docker

FROM nginx:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/model-app/browser/ /usr/share/nginx/html/
COPY --from=build /app/dist/model-app/browser/index.csr.html /usr/share/nginx/html/index.html
EXPOSE 80
