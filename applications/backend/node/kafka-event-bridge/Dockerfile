FROM node:22-alpine
WORKDIR /app
COPY package*.json ./
RUN npm install --omit=dev && npm cache clean --force
COPY src ./src
USER node
ENV NODE_ENV=production
CMD ["node", "src/consumer.js"]
