# Backend Gratuito de Pagamentos — Tessera Launcher

Backend serverless 100% gratuito rodando em **Cloudflare Workers + Cloudflare D1 (SQLite)** integrado à API oficial do **Mercado Pago** (Pix dinâmico com QR Code/Copia e Cola + Cartão via Checkout Pro).

## Por que usar esse backend?
- **Grátis sem exigir cartão de crédito:** 100.000 requisições/dia no plano gratuito da Cloudflare.
- **Zero hibernação:** responde em milissegundos no Brasil a qualquer hora.
- **Segurança:** seu `MP_ACCESS_TOKEN` fica salvo apenas nos Secrets da Cloudflare — nunca dentro do APK.

---

## Passo a Passo para Publicar (5 minutos)

### 1. Pré-requisitos
- Node.js instalado (para usar `npx wrangler`).
- Conta gratuita na [Cloudflare](https://dash.cloudflare.com/).
- Conta no [Mercado Pago Developers](https://www.mercadopago.com.br/developers) com o **Access Token de Produção** da sua aplicação.

### 2. Autenticar na Cloudflare e Criar o Banco D1
Abra o terminal na pasta `backend/`:
```powershell
cd backend
npx wrangler login
npx wrangler d1 create tessera-licenses-db
```
Copie o `database_id` exibido no terminal e cole no arquivo `backend/wrangler.toml`.

Em seguida, crie a tabela no banco remoto:
```powershell
npx wrangler d1 execute tessera-licenses-db --remote --file=./schema.sql
```

### 3. Configurar suas Chaves Secretas
```powershell
npx wrangler secret put MP_ACCESS_TOKEN
# Cole seu Access Token de Produção do Mercado Pago

npx wrangler secret put LICENSE_PRIVATE_KEY_PKCS8_PEM
# Cole a chave privada ECDSA P-256 (PKCS#8 PEM) correspondente à PUBLIC_KEY_SPKI_B64 do LicenseManager.kt

npx wrangler secret put MP_WEBHOOK_SECRET
# Cole a "Assinatura secreta" gerada em Configuração de webhooks no Mercado Pago (obrigatória para /api/webhook)

# Opcionais / recomendados:
npx wrangler secret put BREVO_API_KEY
# Chave da API Brevo (300 e-mails/dia grátis para qualquer cliente usando seu próprio e-mail remetente, sem precisar de domínio)

npx wrangler secret put RESEND_API_KEY
# Chave da API Resend (alternativa ao Brevo)

npx wrangler secret put OTP_SENDER_EMAIL
# Remetente verificado na Brevo ou Resend (ex: Tessera Launcher <seuemail@gmail.com>)

npx wrangler secret put PUBLIC_WORKER_ORIGIN
# Origem HTTPS canônica do Worker (ex: https://tessera-pay.tessera-kenned.workers.dev)

npx wrangler secret put GOOGLE_WEB_CLIENT_ID
# Web Client ID do Google OAuth para validação do login com Google
```

> **Deploy automático via GitHub Actions:** o workflow `.github/workflows/deploy-backend.yml` sincroniza automaticamente esses secrets sempre que cadastrados em **GitHub → Settings → Secrets and variables → Actions** com os nomes `MP_ACCESS_TOKEN`, `LICENSE_PRIVATE_KEY_PKCS8_PEM`, `MP_WEBHOOK_SECRET`, `BREVO_API_KEY`, `RESEND_API_KEY`, `OTP_SENDER_EMAIL`, `PUBLIC_WORKER_ORIGIN` e `TESSERA_GOOGLE_WEB_CLIENT_ID` (além de `CLOUDFLARE_API_TOKEN` e opcionalmente `CLOUDFLARE_ACCOUNT_ID`).

### 4. Fazer Deploy
```powershell
npx wrangler deploy
```
O terminal exibirá a URL pública do seu serviço, por exemplo:
`https://tessera-pay.seu-usuario.workers.dev`

### 5. Vincular no App Android
Abra o arquivo `app/src/main/java/com/tessera/launcher/data/helper/PaymentServiceClient.kt` e substitua `BACKEND_BASE_URL` pela URL gerada no passo anterior.

---

## Como alterar planos e preços
Edite o objeto `PLANS` no topo de `backend/src/index.js` (`pro_monthly` e `pro_lifetime`) e rode novamente `npx wrangler deploy`. As mudanças refletem imediatamente no modal do app sem precisar publicar novo APK.
