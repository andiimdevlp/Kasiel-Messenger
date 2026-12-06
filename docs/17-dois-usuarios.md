# Teste com dois cadastros fixos

Status: **pronto para teste** em 06/12/2026.

![Dois usuários](assets/fase5/02-dois-usuarios.png)

O backend já tem dois usuários fixos e uma conversa direta entre eles. Basta subir o backend e
entrar com cada telefone em um aparelho/emulador.

## 1. Contas

| Pessoa | Telefone | Código OTP |
| --- | --- | --- |
| Anderson | `5562982391269` (`+55 62 98239-1269`) | `428310` |
| Kauã | `5562920029776` (`+55 62 92002-9776`) | `428310` |

O backend normaliza o telefone (remove espaços, `+`, parênteses e hífens), então pode digitar com ou
sem formatação.

## 2. Conversa já criada

- ID: `c_anderson_kaua`
- Participantes: `u_anderson`, `u_kaua`
- Mensagens iniciais:
  - Anderson: “Oi, Kauã! Testando o Kasiel.”
  - Kauã: “Oi, Anderson! Chegou certinho.”

Anderson vê “Kauã” na lista; Kauã vê “Anderson”.

## 3. Como testar

### Backend

```bash
./gradlew -p backend run      # porta 8085
```

### Dois emuladores/aparelhos

1. Instale o mesmo APK de debug nos dois (`app/build/outputs/apk/debug/app-debug.apk`).
2. No primeiro, entre com `5562982391269` e código `428310`.
3. No segundo, entre com `5562920029776` e código `428310`.
4. Abra a conversa e troque mensagens; o WebSocket entrega em tempo real.

Em emulador, o app já aponta para `http://10.0.2.2:8085/`.

### Um emulador só

1. Entre como Anderson, envie uma mensagem.
2. Ajustes → Sair da conta.
3. Entre como Kauã e abra a conversa: a mensagem do Anderson estará lá.
4. O contrário também funciona.

### Aparelho físico

O APK de debug aponta para `10.0.2.2` (só emulador). Para celular físico, ajuste
`API_BASE_URL` do debug para o IP da máquina na rede local (ex.: `http://192.168.0.10:8085/`) e
rebuilde/instale. O manifest de debug já permite cleartext.

## 4. Verificação feita

| Verificação | Resultado |
| --- | --- |
| login Anderson | header “Olá, Anderson” |
| login Kauã | header “Olá, Kauã” |
| conversa entre eles | “Kauã” para Anderson e “Anderson” para Kauã |
| mensagens iniciais | visíveis |
| backend | teste automatizado dos dois logins e mensagem cruzada |
| CI | run #29 verde (Android + backend) |

## 5. Persistência

- Usuários, conversas, mensagens, leituras e tokens de push ficam em `data/state.json`
  (`STATE_FILE`), gravados de forma atômica.
- Uploads ficam em `data/uploads` (`STORAGE_DIR`).
- Reiniciar o backend **não recria** Anderson/Kauã nem apaga mensagens: o estado é restaurado.
- Faça backup da pasta `data/` antes de atualizar.
- OTPs em aberto continuam efêmeros (reiniciam junto com o processo).

## 6. Limitações

1. A persistência é um arquivo JSON local, não Postgres; indicado para testes, não produção.
2. OTP é fixo (`428310`) e não envia SMS.
3. Sem E2EE nesta versão.
4. Os dois usuários precisam alcançar o mesmo backend.
5. A conversa é semeada; não há tela de “adicionar contato” para criar outra.
6. Sem backup automático do arquivo de estado.
