/**
 * Tessera Launcher — Backend Serverless de Pagamentos (Cloudflare Workers + D1 + Mercado Pago)
 *
 * Secrets obrigatórios configurados na Cloudflare (`wrangler secret put ...`):
 *   - MP_ACCESS_TOKEN              : Access Token de produção do Mercado Pago
 *   - LICENSE_PRIVATE_KEY_PKCS8_PEM: Chave privada ECDSA P-256 (PKCS#8 PEM) para assinar licenseToken
 *   - MP_WEBHOOK_SECRET            : Assinatura secreta de Webhooks do Mercado Pago (obrigatória — fail-closed)
 *
 * Secrets opcionais para disparo transacional do código OTP de restauração e OAuth:
 *   - BREVO_API_KEY                : Chave da API Brevo (300 e-mails/dia grátis, sem exigir domínio próprio)
 *   - RESEND_API_KEY               : Chave da API Resend (alternativa ao Brevo)
 *   - OTP_SENDER_EMAIL             : Remetente verificado na Brevo/Resend (ex: Tessera Launcher <seuemail@gmail.com>)
 *   - PUBLIC_WORKER_ORIGIN         : Origem HTTPS canônica do Worker (ex: https://tessera-pay.tessera-kenned.workers.dev)
 */

import { renderLandingPage } from "./landing.js";

const MP_STATEMENT_DESCRIPTOR = "TESSERAAPP";
const MP_ITEM_CATEGORY_ID = "services";
const OTP_TTL_MS = 10 * 60 * 1000;
const OTP_COOLDOWN_MS = 60 * 1000;
const OTP_MAX_ATTEMPTS = 5;

const PLANS = {
  pro_monthly: {
    id: "pro_monthly",
    title: "Tessera Pro Mensal",
    subtitle: "Acesso completo aos recursos Pro com renovação flexível.",
    priceBrl: 4.90,
    priceFormatted: "R$ 4,90 / mês",
    durationDays: 30,
    badge: null
  },
  pro_lifetime: {
    id: "pro_lifetime",
    title: "Tessera Pro Vitalício",
    subtitle: "Pague uma única vez e tenha acesso permanente.",
    priceBrl: 24.90,
    priceFormatted: "R$ 24,90",
    durationDays: null,
    badge: "Mais Popular"
  }
};

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Authorization"
};

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...CORS_HEADERS
    }
  });
}

function normalizeEmail(email) {
  return String(email || "").trim().toLowerCase();
}

function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

function base64UrlEncodeBytes(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function pemToArrayBuffer(pem) {
  const b64 = String(pem || "")
    .replace(/-----BEGIN [^-]+-----/g, "")
    .replace(/-----END [^-]+-----/g, "")
    .replace(/\s+/g, "");
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) {
    bytes[i] = bin.charCodeAt(i);
  }
  return bytes.buffer;
}

async function sha256Hex(text) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

/**
 * Assina `payloadObj` com chave privada assimétrica ECDSA P-256 (WebCrypto IEEE P1363 64 bytes).
 * Fail-closed: lança erro se `LICENSE_PRIVATE_KEY_PKCS8_PEM` não estiver configurada.
 */
async function signLicenseTokenEcdsa(payloadObj, privateKeyPem) {
  if (!privateKeyPem || !String(privateKeyPem).trim()) {
    throw new Error("LICENSE_PRIVATE_KEY_PKCS8_PEM não configurada no Worker.");
  }
  const encoder = new TextEncoder();
  const payloadBytes = encoder.encode(JSON.stringify(payloadObj));
  const payloadB64 = base64UrlEncodeBytes(payloadBytes);

  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    pemToArrayBuffer(privateKeyPem),
    { name: "ECDSA", namedCurve: "P-256" },
    false,
    ["sign"]
  );

  // WebCrypto ECDSA produz assinatura IEEE P1363 de 64 bytes (r || s), verificada nativamente pelo APK
  const sigBuffer = await crypto.subtle.sign(
    { name: "ECDSA", hash: { name: "SHA-256" } },
    cryptoKey,
    encoder.encode(payloadB64)
  );
  const sigB64 = base64UrlEncodeBytes(new Uint8Array(sigBuffer));
  return `${payloadB64}.${sigB64}`;
}

function hexToBytes(hex) {
  const clean = String(hex || "").trim().toLowerCase();
  if (!/^[0-9a-f]+$/.test(clean) || clean.length % 2 !== 0) {
    return null;
  }
  const bytes = new Uint8Array(clean.length / 2);
  for (let i = 0; i < bytes.length; i++) {
    bytes[i] = parseInt(clean.slice(i * 2, i * 2 + 2), 16);
  }
  return bytes;
}

function parseMpSignatureHeader(headerValue) {
  const parsed = { ts: null, v1: null };
  if (!headerValue) return parsed;
  for (const part of String(headerValue).split(",")) {
    const eqIndex = part.indexOf("=");
    if (eqIndex <= 0) continue;
    const key = part.slice(0, eqIndex).trim();
    const val = part.slice(eqIndex + 1).trim();
    if (key === "ts") parsed.ts = val;
    if (key === "v1") parsed.v1 = val;
  }
  return parsed;
}

function buildWebhookManifest(dataId, requestId, ts) {
  let manifest = "";
  if (dataId != null && String(dataId).length > 0) {
    manifest += `id:${String(dataId).toLowerCase()};`;
  }
  if (requestId) {
    manifest += `request-id:${requestId};`;
  }
  manifest += `ts:${ts};`;
  return manifest;
}

async function verifyMercadoPagoWebhookSignature(request, url, body, secret) {
  // Fail-closed: nunca aceita webhooks se MP_WEBHOOK_SECRET estiver ausente
  if (!secret || !String(secret).trim()) return false;

  const xSignature = request.headers.get("x-signature");
  const xRequestId = request.headers.get("x-request-id");
  const { ts, v1 } = parseMpSignatureHeader(xSignature);
  const sigBytes = hexToBytes(v1);

  if (!ts || !sigBytes) {
    return false;
  }

  const queryDataId = url.searchParams.get("data.id") || url.searchParams.get("id");
  const bodyDataId = body?.data?.id != null ? String(body.data.id) : null;
  const candidateIds = [];
  if (queryDataId) candidateIds.push(queryDataId);
  if (bodyDataId && !candidateIds.includes(bodyDataId)) candidateIds.push(bodyDataId);
  if (candidateIds.length === 0) candidateIds.push(null);

  const encoder = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    encoder.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["verify"]
  );

  for (const candidateId of candidateIds) {
    const manifest = buildWebhookManifest(candidateId, xRequestId, ts);
    const ok = await crypto.subtle.verify("HMAC", key, sigBytes, encoder.encode(manifest));
    if (ok) return true;
  }

  return false;
}

async function fetchMpPayment(paymentId, mpAccessToken) {
  const res = await fetch(`https://api.mercadopago.com/v1/payments/${encodeURIComponent(paymentId)}`, {
    headers: {
      "Authorization": `Bearer ${mpAccessToken}`,
      "Accept": "application/json"
    }
  });
  if (!res.ok) return null;
  return await res.json();
}

async function searchMpPaymentByExternalRef(externalRef, mpAccessToken) {
  const url = `https://api.mercadopago.com/v1/payments/search?external_reference=${encodeURIComponent(externalRef)}&sort=date_created&criteria=desc&limit=1`;
  const res = await fetch(url, {
    headers: {
      "Authorization": `Bearer ${mpAccessToken}`,
      "Accept": "application/json"
    }
  });
  if (!res.ok) return null;
  const data = await res.json();
  return Array.isArray(data.results) && data.results.length > 0 ? data.results[0] : null;
}

async function activateLicenseFromMpPayment(mpPayment, env) {
  if (!mpPayment || mpPayment.status !== "approved") {
    return null;
  }

  const now = Date.now();
  const mpPaymentId = String(mpPayment.id);
  const externalRef = mpPayment.external_reference || null;
  const metaPlanId = mpPayment.metadata?.plan_id || null;
  const metaEmail = mpPayment.metadata?.email ? normalizeEmail(mpPayment.metadata.email) : null;

  let existingRow = null;
  if (externalRef) {
    existingRow = await env.DB.prepare(
      "SELECT * FROM licenses WHERE external_reference = ? LIMIT 1"
    ).bind(externalRef).first();
  }
  if (!existingRow) {
    existingRow = await env.DB.prepare(
      "SELECT * FROM licenses WHERE payment_id = ? LIMIT 1"
    ).bind(mpPaymentId).first();
  }

  const planId = PLANS[metaPlanId]?.id || PLANS[existingRow?.plan_id]?.id || "pro_lifetime";
  const plan = PLANS[planId];
  const email = metaEmail || existingRow?.email || normalizeEmail(mpPayment.payer?.email);
  const method = existingRow?.method || (mpPayment.payment_method_id === "pix" ? "pix" : "card");

  if (!email) return null;

  if (existingRow && existingRow.status === "approved" && existingRow.license_token && existingRow.payment_id === mpPaymentId) {
    return existingRow;
  }

  const activatedAt = existingRow?.activated_at && existingRow.activated_at > 0
    ? existingRow.activated_at
    : now;
  const expiresAt = plan.durationDays
    ? activatedAt + plan.durationDays * 24 * 60 * 60 * 1000
    : null;

  const licenseToken = await signLicenseTokenEcdsa(
    {
      paymentId: mpPaymentId,
      email,
      planId,
      activatedAt,
      expiresAt
    },
    env.LICENSE_PRIVATE_KEY_PKCS8_PEM
  );

  if (existingRow) {
    await env.DB.prepare(
      `UPDATE licenses
       SET payment_id = ?, email = ?, plan_id = ?, method = ?, status = 'approved',
           license_token = ?, activated_at = ?, expires_at = ?, updated_at = ?
       WHERE payment_id = ?`
    )
      .bind(mpPaymentId, email, planId, method, licenseToken, activatedAt, expiresAt, now, existingRow.payment_id)
      .run();
  } else {
    await env.DB.prepare(
      `INSERT INTO licenses (payment_id, external_reference, email, plan_id, method, status, license_token, activated_at, expires_at, updated_at)
       VALUES (?, ?, ?, ?, ?, 'approved', ?, ?, ?, ?)
       ON CONFLICT(payment_id) DO UPDATE SET
         status = 'approved',
         license_token = excluded.license_token,
         activated_at = excluded.activated_at,
         expires_at = excluded.expires_at,
         updated_at = excluded.updated_at`
    )
      .bind(mpPaymentId, externalRef, email, planId, method, licenseToken, activatedAt, expiresAt, now)
      .run();
  }

  return {
    payment_id: mpPaymentId,
    external_reference: externalRef,
    email,
    plan_id: planId,
    method,
    status: "approved",
    license_token: licenseToken,
    activated_at: activatedAt,
    expires_at: expiresAt
  };
}

function resolveCanonicalOrigin(env, fallbackOrigin) {
  const configured = String(env.PUBLIC_WORKER_ORIGIN || "").trim().replace(/\/+$/, "");
  if (configured.startsWith("https://")) return configured;
  return fallbackOrigin;
}

async function handleCreateCheckout(request, env, fallbackOrigin) {
  if (!env.MP_ACCESS_TOKEN || !env.LICENSE_PRIVATE_KEY_PKCS8_PEM) {
    return jsonResponse({ error: "Serviço de pagamentos em configuração." }, 500);
  }

  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ error: "Corpo JSON inválido." }, 400);
  }

  const plan = PLANS[body.planId];
  const email = normalizeEmail(body.email);
  const method = body.method === "card" ? "card" : "pix";

  if (!plan) {
    return jsonResponse({ error: "Plano inválido." }, 400);
  }
  if (!isValidEmail(email)) {
    return jsonResponse({ error: "Informe um e-mail válido para vincular sua licença." }, 400);
  }

  const externalRef = `tess_${crypto.randomUUID()}`;
  const now = Date.now();
  const canonicalOrigin = resolveCanonicalOrigin(env, fallbackOrigin);
  const webhookUrl = `${canonicalOrigin}/api/webhook?source_news=webhooks`;

  if (method === "pix") {
    const mpPayload = {
      transaction_amount: plan.priceBrl,
      description: `${plan.title} — Tessera Launcher`,
      payment_method_id: "pix",
      statement_descriptor: MP_STATEMENT_DESCRIPTOR,
      external_reference: externalRef,
      notification_url: webhookUrl,
      payer: { email },
      additional_info: {
        items: [
          {
            id: plan.id,
            title: plan.title,
            description: plan.subtitle,
            category_id: MP_ITEM_CATEGORY_ID,
            quantity: 1,
            unit_price: plan.priceBrl
          }
        ]
      },
      metadata: {
        plan_id: plan.id,
        email
      }
    };

    const mpRes = await fetch("https://api.mercadopago.com/v1/payments", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.MP_ACCESS_TOKEN}`,
        "Content-Type": "application/json",
        "X-Idempotency-Key": externalRef
      },
      body: JSON.stringify(mpPayload)
    });

    const mpData = await mpRes.json();
    if (!mpRes.ok) {
      return jsonResponse({
        error: mpData.message || "Falha ao criar cobrança Pix no Mercado Pago."
      }, 502);
    }

    const paymentId = String(mpData.id);
    const txData = mpData.point_of_interaction?.transaction_data || {};

    await env.DB.prepare(
      `INSERT INTO licenses (payment_id, external_reference, email, plan_id, method, status, activated_at, expires_at, updated_at)
       VALUES (?, ?, ?, ?, 'pix', 'pending', 0, NULL, ?)`
    )
      .bind(paymentId, externalRef, email, plan.id, now)
      .run();

    return jsonResponse({
      paymentId,
      externalReference: externalRef,
      planId: plan.id,
      method: "pix",
      status: mpData.status || "pending",
      pixCopyPaste: txData.qr_code || null,
      qrCodeBase64: txData.qr_code_base64 || null,
      checkoutUrl: txData.ticket_url || null
    });
  }

  const prefPayload = {
    items: [
      {
        id: plan.id,
        title: plan.title,
        description: plan.subtitle,
        category_id: MP_ITEM_CATEGORY_ID,
        quantity: 1,
        currency_id: "BRL",
        unit_price: plan.priceBrl
      }
    ],
    payer: { email },
    statement_descriptor: MP_STATEMENT_DESCRIPTOR,
    external_reference: externalRef,
    notification_url: webhookUrl,
    metadata: {
      plan_id: plan.id,
      email
    },
    back_urls: {
      success: `tessera://payment/callback?status=approved&plan=${plan.id}&ref=${externalRef}`,
      pending: `tessera://payment/callback?status=pending&plan=${plan.id}&ref=${externalRef}`,
      failure: `tessera://payment/callback?status=failure&plan=${plan.id}&ref=${externalRef}`
    },
    auto_return: "approved"
  };

  const prefRes = await fetch("https://api.mercadopago.com/checkout/preferences", {
    method: "POST",
    headers: {
      "Authorization": `Bearer ${env.MP_ACCESS_TOKEN}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify(prefPayload)
  });

  const prefData = await prefRes.json();
  if (!prefRes.ok) {
    return jsonResponse({
      error: prefData.message || "Falha ao criar sessão de cartão no Mercado Pago."
    }, 502);
  }

  await env.DB.prepare(
    `INSERT INTO licenses (payment_id, external_reference, email, plan_id, method, status, activated_at, expires_at, updated_at)
     VALUES (?, ?, ?, ?, 'card', 'pending', 0, NULL, ?)`
  )
    .bind(externalRef, externalRef, email, plan.id, now)
    .run();

  return jsonResponse({
    paymentId: externalRef,
    externalReference: externalRef,
    planId: plan.id,
    method: "card",
    status: "pending",
    pixCopyPaste: null,
    qrCodeBase64: null,
    checkoutUrl: prefData.init_point || prefData.sandbox_init_point || null
  });
}

async function handleWebhook(request, env) {
  if (!env.MP_ACCESS_TOKEN || !env.LICENSE_PRIVATE_KEY_PKCS8_PEM) {
    return jsonResponse({ ok: false }, 500);
  }

  const url = new URL(request.url);
  let body = {};
  try {
    body = await request.json();
  } catch {
    // Webhooks querystring-only
  }

  const isSignatureValid = await verifyMercadoPagoWebhookSignature(
    request,
    url,
    body,
    env.MP_WEBHOOK_SECRET
  );
  if (!isSignatureValid) {
    return jsonResponse({ error: "Assinatura webhook inválida." }, 401);
  }

  const topic = body.type || body.topic || url.searchParams.get("topic") || url.searchParams.get("type");
  const dataId = body.data?.id || url.searchParams.get("data.id") || url.searchParams.get("id");

  if (topic === "payment" && dataId) {
    const mpPayment = await fetchMpPayment(dataId, env.MP_ACCESS_TOKEN);
    if (mpPayment && mpPayment.status === "approved") {
      await activateLicenseFromMpPayment(mpPayment, env);
    }
  }

  return jsonResponse({ received: true }, 200);
}

/**
 * Status ativo apenas por `paymentId` / `external_reference` (UUID unguessable gerado na sessão).
 * Consultas abertas apenas com `?email=` foram bloqueadas contra enumeração/IDOR e exigem OTP.
 */
async function handleStatusByPaymentId(url, env) {
  const paymentIdParam = (url.searchParams.get("paymentId") || "").trim();
  const emailParam = normalizeEmail(url.searchParams.get("email") || "");
  const now = Date.now();

  if (emailParam && !paymentIdParam) {
    return jsonResponse({
      status: "verification_required",
      isProActive: false,
      message: "Por segurança, solicite o código de verificação enviado ao seu e-mail para restaurar sua licença."
    }, 403);
  }

  if (!paymentIdParam) {
    return jsonResponse({ error: "Informe paymentId válido." }, 400);
  }

  let row = await env.DB.prepare(
    "SELECT * FROM licenses WHERE payment_id = ? OR external_reference = ? LIMIT 1"
  ).bind(paymentIdParam, paymentIdParam).first();

  if ((!row || row.status !== "approved") && env.MP_ACCESS_TOKEN && env.LICENSE_PRIVATE_KEY_PKCS8_PEM) {
    let mpPayment = null;
    if (/^\d+$/.test(paymentIdParam)) {
      mpPayment = await fetchMpPayment(paymentIdParam, env.MP_ACCESS_TOKEN);
    } else {
      mpPayment = await searchMpPaymentByExternalRef(paymentIdParam, env.MP_ACCESS_TOKEN);
    }
    if (mpPayment && mpPayment.status === "approved") {
      row = await activateLicenseFromMpPayment(mpPayment, env);
    }
  }

  if (!row) {
    return jsonResponse({ status: "pending", isProActive: false });
  }

  const isExpired = row.expires_at != null && row.expires_at <= now;
  const isProActive = row.status === "approved" && !isExpired;

  return jsonResponse({
    status: isExpired ? "expired" : row.status,
    isProActive,
    activePlanId: row.plan_id,
    licensedEmail: row.email,
    licenseToken: isProActive ? (row.license_token || null) : null,
    activatedAt: row.activated_at || 0,
    expiresAt: row.expires_at || 0
  });
}

async function searchApprovedMpPaymentsByEmail(email, mpAccessToken) {
  const url = `https://api.mercadopago.com/v1/payments/search?payer.email=${encodeURIComponent(email)}&status=approved&sort=date_created&criteria=desc&limit=5`;
  const res = await fetch(url, {
    headers: {
      "Authorization": `Bearer ${mpAccessToken}`,
      "Accept": "application/json"
    }
  });
  if (!res.ok) return [];
  const data = await res.json();
  return Array.isArray(data.results) ? data.results : [];
}

async function reconcilePendingLicensesForEmail(email, env, now) {
  if (!env.MP_ACCESS_TOKEN || !env.LICENSE_PRIVATE_KEY_PKCS8_PEM) {
    return null;
  }

  const pendingRows = await env.DB.prepare(
    `SELECT payment_id, external_reference FROM licenses
     WHERE LOWER(email) = LOWER(?) AND status != 'approved'
     ORDER BY updated_at DESC
     LIMIT 5`
  ).bind(email).all();

  for (const pending of pendingRows?.results || []) {
    const pid = String(pending.payment_id || "").trim();
    const extRef = String(pending.external_reference || pid).trim();
    const mpPayment = /^\d+$/.test(pid)
      ? await fetchMpPayment(pid, env.MP_ACCESS_TOKEN)
      : await searchMpPaymentByExternalRef(extRef, env.MP_ACCESS_TOKEN);

    if (mpPayment && mpPayment.status === "approved") {
      const activated = await activateLicenseFromMpPayment(mpPayment, env);
      if (activated && (!activated.expires_at || activated.expires_at > now)) {
        return activated;
      }
    }
  }

  const mpResults = await searchApprovedMpPaymentsByEmail(email, env.MP_ACCESS_TOKEN);
  for (const mpPayment of mpResults) {
    if (!mpPayment || mpPayment.status !== "approved") continue;
    const isTesseraPayment =
      String(mpPayment.external_reference || "").startsWith("tess_") ||
      Boolean(mpPayment.metadata?.plan_id);
    if (!isTesseraPayment) continue;

    const metaEmail = mpPayment.metadata?.email ? normalizeEmail(mpPayment.metadata.email) : "";
    const payerEmail = mpPayment.payer?.email ? normalizeEmail(mpPayment.payer.email) : "";
    if (metaEmail !== email && payerEmail !== email) continue;

    const activated = await activateLicenseFromMpPayment(mpPayment, env);
    if (activated && (!activated.expires_at || activated.expires_at > now)) {
      return activated;
    }
  }

  return null;
}

function parseSenderIdentity(rawSender, defaultName = "Tessera Launcher") {
  const clean = String(rawSender || "").trim();
  const match = clean.match(/^(.+?)\s*<([^<>]+)>$/);
  if (match) {
    return {
      name: match[1].trim().replace(/^["']|["']$/g, "") || defaultName,
      email: normalizeEmail(match[2])
    };
  }
  return {
    name: defaultName,
    email: normalizeEmail(clean)
  };
}

async function extractEmailProviderError(res) {
  let detail = `HTTP ${res.status}`;
  try {
    const errJson = await res.json();
    if (errJson?.message) detail = errJson.message;
    else if (errJson?.error) detail = String(errJson.error);
  } catch {
    // ignora erro de parse
  }
  return detail;
}

async function sendOtpEmail(toEmail, otpCode, env) {
  const subject = "Seu código de restauração — Tessera Pro";
  const textContent = `Seu código de verificação para restaurar o Tessera Pro é: ${otpCode}\nVálido por 10 minutos.`;

  const brevoApiKey = String(env.BREVO_API_KEY || "").trim();
  if (brevoApiKey) {
    const sender = parseSenderIdentity(env.OTP_SENDER_EMAIL);
    if (!isValidEmail(sender.email)) {
      return {
        ok: false,
        status: 500,
        error: "Configure OTP_SENDER_EMAIL com o e-mail remetente verificado na Brevo (ex: Tessera Launcher <seuemail@gmail.com>)."
      };
    }

    const brevoRes = await fetch("https://api.brevo.com/v3/smtp/email", {
      method: "POST",
      headers: {
        "api-key": brevoApiKey,
        "Content-Type": "application/json",
        "Accept": "application/json"
      },
      body: JSON.stringify({
        sender: {
          name: sender.name,
          email: sender.email
        },
        to: [{ email: toEmail }],
        subject,
        textContent
      })
    });

    if (!brevoRes.ok) {
      const detail = await extractEmailProviderError(brevoRes);
      return {
        ok: false,
        status: 502,
        error: `Falha ao enviar o e-mail de verificação (${detail}).`
      };
    }
    return { ok: true };
  }

  const resendApiKey = String(env.RESEND_API_KEY || "").trim();
  if (resendApiKey) {
    const senderEmail = String(env.OTP_SENDER_EMAIL || "").trim() || "Tessera Launcher <onboarding@resend.dev>";
    const resendRes = await fetch("https://api.resend.com/emails", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${resendApiKey}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        from: senderEmail,
        to: [toEmail],
        subject,
        text: textContent
      })
    });

    if (!resendRes.ok) {
      const detail = await extractEmailProviderError(resendRes);
      return {
        ok: false,
        status: 502,
        error: `Falha ao enviar o e-mail de verificação (${detail}).`
      };
    }
    return { ok: true };
  }

  return {
    ok: false,
    status: 500,
    error: "Serviço de envio de e-mail não configurado no servidor (BREVO_API_KEY ou RESEND_API_KEY ausente)."
  };
}

async function handleRequestRestoreOtp(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ error: "Corpo JSON inválido." }, 400);
  }

  const email = normalizeEmail(body.email);
  if (!isValidEmail(email)) {
    return jsonResponse({ error: "Informe um e-mail válido." }, 400);
  }

  const now = Date.now();
  const existingOtp = await env.DB.prepare(
    "SELECT * FROM restore_otp_codes WHERE email = ? LIMIT 1"
  ).bind(email).first();

  if (existingOtp && now - existingOtp.requested_at < OTP_COOLDOWN_MS) {
    return jsonResponse({ error: "Aguarde 60 segundos antes de solicitar um novo código." }, 429);
  }

  let licenseRow = await env.DB.prepare(
    `SELECT payment_id FROM licenses
     WHERE LOWER(email) = LOWER(?)
       AND status = 'approved'
       AND (expires_at IS NULL OR expires_at > ?)
     LIMIT 1`
  ).bind(email, now).first();

  if (!licenseRow) {
    licenseRow = await reconcilePendingLicensesForEmail(email, env, now);
  }

  if (!licenseRow) {
    return jsonResponse({
      sent: false,
      status: "not_found",
      message: "Nenhuma licença ativa encontrada para este e-mail."
    });
  }

  if (!String(env.BREVO_API_KEY || "").trim() && !String(env.RESEND_API_KEY || "").trim()) {
    return jsonResponse({
      error: "Serviço de envio de e-mail não configurado no servidor (BREVO_API_KEY ou RESEND_API_KEY ausente)."
    }, 500);
  }

  const randomArray = new Uint32Array(1);
  crypto.getRandomValues(randomArray);
  const otpCode = String(100000 + (randomArray[0] % 900000));
  const codeHash = await sha256Hex(`${email}:${otpCode}`);

  await env.DB.prepare(
    `INSERT INTO restore_otp_codes (email, code_hash, expires_at, attempts, requested_at)
     VALUES (?, ?, ?, 0, ?)
     ON CONFLICT(email) DO UPDATE SET
       code_hash = excluded.code_hash,
       expires_at = excluded.expires_at,
       attempts = 0,
       requested_at = excluded.requested_at`
  ).bind(email, codeHash, now + OTP_TTL_MS, now).run();

  const sendResult = await sendOtpEmail(email, otpCode, env);
  if (!sendResult.ok) {
    await env.DB.prepare("DELETE FROM restore_otp_codes WHERE email = ?").bind(email).run();
    return jsonResponse({ error: sendResult.error }, sendResult.status);
  }

  return jsonResponse({
    sent: true,
    status: "otp_sent",
    message: "Código de 6 dígitos enviado para o e-mail informado."
  });
}

async function handleVerifyRestoreOtp(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ error: "Corpo JSON inválido." }, 400);
  }

  const email = normalizeEmail(body.email);
  const code = String(body.code || "").trim();
  if (!isValidEmail(email) || !/^\d{6}$/.test(code)) {
    return jsonResponse({ error: "Informe o e-mail e o código numérico de 6 dígitos." }, 400);
  }

  const now = Date.now();
  const otpRow = await env.DB.prepare(
    "SELECT * FROM restore_otp_codes WHERE email = ? LIMIT 1"
  ).bind(email).first();

  if (!otpRow || otpRow.expires_at <= now || otpRow.attempts >= OTP_MAX_ATTEMPTS) {
    return jsonResponse({ error: "Código inválido ou expirado. Solicite um novo código." }, 401);
  }

  const expectedHash = await sha256Hex(`${email}:${code}`);
  if (expectedHash !== otpRow.code_hash) {
    await env.DB.prepare(
      "UPDATE restore_otp_codes SET attempts = attempts + 1 WHERE email = ?"
    ).bind(email).run();
    return jsonResponse({ error: "Código de verificação incorreto." }, 401);
  }

  await env.DB.prepare("DELETE FROM restore_otp_codes WHERE email = ?").bind(email).run();

  const row = await env.DB.prepare(
    `SELECT * FROM licenses
     WHERE LOWER(email) = LOWER(?)
       AND status = 'approved'
       AND (expires_at IS NULL OR expires_at > ?)
     ORDER BY activated_at DESC
     LIMIT 1`
  ).bind(email, now).first();

  if (!row) {
    return jsonResponse({
      status: "not_found",
      isProActive: false,
      message: "Nenhuma licença ativa encontrada para este e-mail."
    });
  }

  let token = row.license_token;
  if (env.LICENSE_PRIVATE_KEY_PKCS8_PEM) {
    token = await signLicenseTokenEcdsa(
      {
        paymentId: row.payment_id,
        email: row.email,
        planId: row.plan_id,
        activatedAt: row.activated_at || now,
        expiresAt: row.expires_at || null
      },
      env.LICENSE_PRIVATE_KEY_PKCS8_PEM
    );
    await env.DB.prepare("UPDATE licenses SET license_token = ?, updated_at = ? WHERE payment_id = ?")
      .bind(token, now, row.payment_id)
      .run();
  }

  return jsonResponse({
    status: "approved",
    isProActive: true,
    activePlanId: row.plan_id,
    licensedEmail: row.email,
    licenseToken: token,
    activatedAt: row.activated_at || 0,
    expiresAt: row.expires_at || 0
  });
}

// Cache em memória de chaves públicas JWKS do Google (RS256)
const GOOGLE_JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs";
const GOOGLE_JWKS_TTL_MS = 60 * 60 * 1000;
let cachedGoogleJwks = { keys: [], fetchedAt: 0 };

function base64UrlToUint8Array(b64url) {
  const padded = String(b64url || "")
    .replace(/-/g, "+")
    .replace(/_/g, "/")
    .padEnd(Math.ceil(String(b64url || "").length / 4) * 4, "=");
  const bin = atob(padded);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) {
    bytes[i] = bin.charCodeAt(i);
  }
  return bytes;
}

function parseJwtParts(token) {
  const parts = String(token || "").trim().split(".");
  if (parts.length !== 3) {
    throw new Error("ID token do Google em formato inválido.");
  }
  const decoder = new TextDecoder();
  const header = JSON.parse(decoder.decode(base64UrlToUint8Array(parts[0])));
  const payload = JSON.parse(decoder.decode(base64UrlToUint8Array(parts[1])));
  const signature = base64UrlToUint8Array(parts[2]);
  const signingInput = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
  return { header, payload, signature, signingInput };
}

async function fetchGoogleJwks(forceRefresh = false) {
  const now = Date.now();
  if (!forceRefresh && cachedGoogleJwks.keys.length > 0 && now - cachedGoogleJwks.fetchedAt < GOOGLE_JWKS_TTL_MS) {
    return cachedGoogleJwks.keys;
  }
  const res = await fetch(GOOGLE_JWKS_URL, { headers: { Accept: "application/json" } });
  if (!res.ok) {
    throw new Error(`Falha ao obter chaves públicas do Google (${res.status}).`);
  }
  const data = await res.json();
  const keys = Array.isArray(data?.keys) ? data.keys : [];
  if (keys.length === 0) {
    throw new Error("Conjunto de chaves públicas do Google vazio.");
  }
  cachedGoogleJwks = { keys, fetchedAt: now };
  return keys;
}

function validateGoogleClaims(payload, expectedClientId) {
  if (!expectedClientId) {
    throw new Error("GOOGLE_WEB_CLIENT_ID não configurado no Worker.");
  }
  const validIss = payload?.iss === "https://accounts.google.com" || payload?.iss === "accounts.google.com";
  if (!validIss) {
    throw new Error("Emissor do token Google inválido.");
  }
  const audMatch = Array.isArray(payload?.aud)
    ? payload.aud.includes(expectedClientId)
    : payload?.aud === expectedClientId;
  if (!audMatch) {
    throw new Error("Audience (Client ID) do token Google não corresponde ao app.");
  }
  const nowSec = Math.floor(Date.now() / 1000);
  if (!payload?.exp || Number(payload.exp) <= nowSec - 30) {
    throw new Error("Sessão do Google expirada. Tente novamente.");
  }
  const email = normalizeEmail(payload?.email);
  if (!isValidEmail(email) || payload?.email_verified !== true) {
    throw new Error("Conta Google sem e-mail verificado.");
  }
  if (!payload?.sub) {
    throw new Error("Identificador da conta Google ausente.");
  }
  return {
    sub: String(payload.sub),
    email,
    displayName: String(payload.name || payload.given_name || "").trim(),
    givenName: String(payload.given_name || "").trim(),
    avatarUrl: payload.picture ? String(payload.picture).trim() : null
  };
}

async function verifyGoogleIdToken(idToken, expectedClientId) {
  const { header, payload, signature, signingInput } = parseJwtParts(idToken);
  if (header?.alg !== "RS256" || !header?.kid) {
    throw new Error("Algoritmo ou kid do token Google inválido.");
  }

  let keys = await fetchGoogleJwks(false);
  let jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) {
    keys = await fetchGoogleJwks(true);
    jwk = keys.find((k) => k.kid === header.kid);
  }
  if (!jwk) {
    throw new Error("Chave pública do Google não encontrada para validar o login.");
  }

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: { name: "SHA-256" } },
    false,
    ["verify"]
  );
  const ok = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    signature,
    signingInput
  );
  if (!ok) {
    throw new Error("Assinatura do token Google inválida.");
  }

  return validateGoogleClaims(payload, expectedClientId);
}

async function handleGoogleAuth(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ error: "Corpo JSON inválido." }, 400);
  }

  const idToken = String(body?.idToken || "").trim();
  if (!idToken) {
    return jsonResponse({ error: "Token de identidade do Google ausente." }, 400);
  }

  const expectedClientId = String(env.GOOGLE_WEB_CLIENT_ID || "").trim();
  let googleUser;
  try {
    googleUser = await verifyGoogleIdToken(idToken, expectedClientId);
  } catch (err) {
    return jsonResponse({ error: err?.message || "Não foi possível validar o login com Google." }, 401);
  }

  const now = Date.now();
  await env.DB.prepare(
    `INSERT INTO users (google_sub, email, display_name, avatar_url, created_at, last_login_at)
     VALUES (?, ?, ?, ?, ?, ?)
     ON CONFLICT(google_sub) DO UPDATE SET
       email = excluded.email,
       display_name = excluded.display_name,
       avatar_url = excluded.avatar_url,
       last_login_at = excluded.last_login_at`
  ).bind(
    googleUser.sub,
    googleUser.email,
    googleUser.displayName,
    googleUser.avatarUrl,
    now,
    now
  ).run();

  let row = await env.DB.prepare(
    `SELECT * FROM licenses
     WHERE LOWER(email) = LOWER(?)
       AND status = 'approved'
       AND (expires_at IS NULL OR expires_at > ?)
     ORDER BY activated_at DESC
     LIMIT 1`
  ).bind(googleUser.email, now).first();

  if (!row) {
    row = await reconcilePendingLicensesForEmail(googleUser.email, env, now);
  }

  if (!row) {
    return jsonResponse({
      authenticated: true,
      status: "authenticated_trial",
      isProActive: false,
      user: googleUser,
      message: "Conta Google conectada. Avaliação Pro de 72h disponível."
    });
  }

  let token = row.license_token;
  if (env.LICENSE_PRIVATE_KEY_PKCS8_PEM) {
    token = await signLicenseTokenEcdsa(
      {
        paymentId: row.payment_id,
        email: row.email,
        planId: row.plan_id,
        activatedAt: row.activated_at || now,
        expiresAt: row.expires_at || null
      },
      env.LICENSE_PRIVATE_KEY_PKCS8_PEM
    );
    await env.DB.prepare("UPDATE licenses SET license_token = ?, updated_at = ? WHERE payment_id = ?")
      .bind(token, now, row.payment_id)
      .run();
  }

  return jsonResponse({
    authenticated: true,
    status: "approved",
    isProActive: true,
    activePlanId: row.plan_id,
    licensedEmail: row.email,
    licenseToken: token,
    activatedAt: row.activated_at || 0,
    expiresAt: row.expires_at || 0,
    user: googleUser,
    message: "Conta Google conectada e assinatura Pro restaurada!"
  });
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    const url = new URL(request.url);

    if ((request.method === "GET" || request.method === "HEAD") && (url.pathname === "/" || url.pathname === "/index.html")) {
      return new Response(request.method === "HEAD" ? null : renderLandingPage(PLANS), {
        headers: {
          "Content-Type": "text/html; charset=utf-8",
          "Cache-Control": "public, max-age=300",
          "X-Content-Type-Options": "nosniff",
          "Referrer-Policy": "strict-origin-when-cross-origin"
        }
      });
    }

    if (request.method === "GET" && url.pathname === "/favicon.ico") {
      return new Response(null, { status: 204 });
    }

    if (request.method === "GET" && url.pathname === "/api/plans") {
      return jsonResponse({ plans: Object.values(PLANS) });
    }

    if (request.method === "POST" && url.pathname === "/api/auth/google") {
      return handleGoogleAuth(request, env);
    }

    if (request.method === "POST" && url.pathname === "/api/checkout/create") {
      return handleCreateCheckout(request, env, url.origin);
    }

    if (request.method === "POST" && url.pathname === "/api/webhook") {
      return handleWebhook(request, env);
    }

    if (request.method === "GET" && url.pathname === "/api/checkout/status") {
      return handleStatusByPaymentId(url, env);
    }

    if (request.method === "POST" && url.pathname === "/api/restore/request-code") {
      return handleRequestRestoreOtp(request, env);
    }

    if (request.method === "POST" && url.pathname === "/api/restore/verify") {
      return handleVerifyRestoreOtp(request, env);
    }

    return jsonResponse({ error: "Rota não encontrada." }, 404);
  }
};
