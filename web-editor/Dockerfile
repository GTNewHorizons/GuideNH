FROM node:20-alpine
WORKDIR /app
COPY package.json package-lock.json* ./
RUN npm ci --omit=dev
COPY public ./public
COPY scripts ./scripts
COPY server.mjs ./server.mjs
RUN chown -R node:node /app
USER node
ENV NODE_ENV=production
EXPOSE 8787
CMD ["npm", "start"]
