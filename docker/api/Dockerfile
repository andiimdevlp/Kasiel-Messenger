# Mock API do Kasiel Messenger — apenas desenvolvimento.
# Sem dependências npm: copia um único arquivo e roda.

FROM node:22-alpine

WORKDIR /app
COPY server.mjs ./

ENV NODE_ENV=development \
    PORT=8080

EXPOSE 8080
USER node

HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=5 \
    CMD node -e "fetch('http://127.0.0.1:8080/health').then(r=>process.exit(r.ok?0:1)).catch(()=>process.exit(1))"

CMD ["node", "server.mjs"]
