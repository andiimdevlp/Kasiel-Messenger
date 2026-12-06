# Armazenamento — local agora, S3 pronto

Status: **implementado e testado** em 06/12/2026.

O S3 está pronto no código, mas **não é usado**: o padrão continua sendo **disco local**. A troca
futura é só configuração (`STORAGE_MODE`), sem mudar o app nem as rotas.

---

## 1. Abstração

```
AttachmentStorage
├── LocalAttachmentStorage   (ATIVO — data/uploads)
└── S3AttachmentStorage      (PRONTO — presigned PUT/GET, S3/MinIO/R2)
```

- `targets(key, contentType, origin)` devolve URL de upload e download.
- `put/get/delete` isolam o meio físico.
- `POST /v1/attachments`, `PUT/GET /mock-upload/{key...}` usam a interface, não o S3 diretamente.
- `GET /health` informa `"storage": "local"` ou `"s3"`.

## 2. Configuração

| Variável | Default | Uso |
| --- | --- | --- |
| `STORAGE_MODE` | `local` | `local` ou `s3` |
| `STORAGE_DIR` | `data/uploads` | diretório do modo local |
| `S3_BUCKET` | — | obrigatório no modo S3 |
| `S3_REGION` | — | ex.: `sa-east-1` |
| `S3_ACCESS_KEY` / `S3_SECRET_KEY` | — | credenciais |
| `S3_ENDPOINT` | AWS | MinIO/R2/Wasabi |
| `S3_PATH_STYLE` | `true` | compatível com MinIO |

Exemplo em [`backend/.env.example`](../backend/.env.example).

Sem `STORAGE_MODE`, nada de nuvem é inicializado. Com `STORAGE_MODE=s3` e variáveis faltando, o
backend falha na inicialização com mensagem clara (não grava em lugar errado silenciosamente).

## 3. Como o modo local funciona

- O conteúdo vai para `data/uploads/uploads/<uuid>-nome`.
- O content-type fica em `<arquivo>.meta`.
- As URLs continuam no próprio backend (`/mock-upload/...`), então o app atual não muda.
- Sobrevive a reinício do processo (teste de reabertura do storage).
- `data/` é ignorado pelo Git e pode virar volume Docker (`/app/data`).

## 4. Modo S3 (quando quiser ativar)

1. Configure as variáveis `S3_*`.
2. `STORAGE_MODE=s3`.
3. Reinicie o backend.
4. O `POST /v1/attachments` passa a devolver URL pré-assinada de PUT (15 min); o app envia direto
   ao bucket e usa a URL pré-assinada de GET.

Nenhuma alteração no Android é necessária.

## 5. Testes

| Verificação | Resultado |
| --- | --- |
| backend | **7/7**, 0 falhas |
| gravação/leitura local | OK |
| content-type | preservado |
| reinício do storage | bytes continuam disponíveis |
| path traversal | rejeitado |
| default local | OK |
| S3 sem config | falha explícita |
| CI no GitHub | run #25 verde (backend 7 + Android 18) |

## 6. Limitações

1. Não há migração automática dos arquivos locais para o S3.
2. S3/MinIO não foi exercitado de ponta a ponta (sem credenciais/bucket nesta máquina).
3. URLs pré-assinadas expiram em 15 min; o app atual não renova URL antiga.
4. Sem CDN, cache de borda ou limpeza de órfãos.
5. Ainda não há quota/tamanho máximo por usuário.

## 7. Próximo passo

Quando houver bucket: subir MinIO no Compose, rodar o backend com `STORAGE_MODE=s3`, enviar uma
imagem pelo app e validar PUT/GET direto no bucket. Antes disso, local continua sendo o caminho
suportado.
