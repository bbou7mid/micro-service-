FROM node:22-alpine
WORKDIR /app
ENV NODE_ENV=production
COPY package.json package-lock.json ./
# --ignore-scripts : aucun paquet n'execute de code pendant l'installation
RUN npm ci --omit=dev --ignore-scripts
COPY src ./src
USER node
EXPOSE 8087
CMD ["node", "src/server.js"]
