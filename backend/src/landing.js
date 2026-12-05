/**
 * Tessera Launcher — Landing page servida em `GET /` pelo Worker tessera-pay.
 * HTML 100% autocontido (sem build, sem assets externos além da fonte Inter).
 */

const REPO_URL = "https://github.com/beyonder96/tessera-launcher";
const RELEASES_URL = `${REPO_URL}/releases/latest`;

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function renderPlanCard(plan) {
  const featured = Boolean(plan.badge);
  const [price, period] = String(plan.priceFormatted).split(" / ");
  return `
      <article class="plan${featured ? " plan--featured" : ""}">
        ${featured ? `<span class="plan__badge">${escapeHtml(plan.badge)}</span>` : ""}
        <h3 class="plan__title">${escapeHtml(plan.title)}</h3>
        <p class="plan__price">${escapeHtml(price)}${period ? `<span>/ ${escapeHtml(period)}</span>` : `<span>único</span>`}</p>
        <p class="plan__subtitle">${escapeHtml(plan.subtitle)}</p>
        <ul class="plan__list">
          <li>Widgets Pro e personalização total</li>
          <li>Pagamento via Pix ou cartão</li>
          <li>Restauração por conta Google</li>
        </ul>
      </article>`;
}

export function renderLandingPage(plans) {
  const planCards = Object.values(plans).map(renderPlanCard).join("");
  const year = new Date().getUTCFullYear();

  return `<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<title>Tessera Launcher — minimalismo que voa</title>
<meta name="description" content="Launcher Android ultra-minimalista em Jetpack Compose. AMOLED, widgets nativos e navegação vertical instantânea.">
<meta name="theme-color" content="#000000">
<meta property="og:title" content="Tessera Launcher">
<meta property="og:description" content="Launcher Android ultra-minimalista. AMOLED, widgets nativos e navegação instantânea.">
<link rel="icon" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'%3E%3Crect width='64' height='64' rx='16' fill='%23000'/%3E%3Ccircle cx='28' cy='28' r='12' fill='none' stroke='%23ECECEC' stroke-width='5'/%3E%3Cpath d='M37 37l11 11' stroke='%23ECECEC' stroke-width='5' stroke-linecap='round'/%3E%3C/svg%3E">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
<style>
  :root{
    --bg:#000;--surface:#0d0d0d;--surface-2:#141414;--border:#262626;
    --text:#ECECEC;--muted:#8a8a8a;--dim:#5a5a5a;
    --g1:#4285F4;--g2:#9B72CB;--g3:#D96570;--g4:#F2A60C;
    --radius:26px;
  }
  *{box-sizing:border-box;margin:0;padding:0}
  html{scroll-behavior:smooth}
  body{
    font-family:Inter,system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;
    background:var(--bg);color:var(--text);line-height:1.6;
    -webkit-font-smoothing:antialiased;overflow-x:hidden;
  }
  a{color:inherit;text-decoration:none}
  .wrap{width:min(1120px,100% - 48px);margin-inline:auto}

  /* ---------- Fundo ---------- */
  .aurora{position:fixed;inset:0;z-index:-1;pointer-events:none;overflow:hidden}
  .aurora::before,.aurora::after{
    content:"";position:absolute;width:60vmax;height:60vmax;border-radius:50%;
    filter:blur(120px);opacity:.18;animation:drift 22s ease-in-out infinite alternate;
  }
  .aurora::before{background:radial-gradient(circle,var(--g1),transparent 60%);top:-25vmax;left:-15vmax}
  .aurora::after{background:radial-gradient(circle,var(--g2),transparent 60%);bottom:-30vmax;right:-20vmax;animation-delay:-11s}
  .grid-bg{
    position:fixed;inset:0;z-index:-1;pointer-events:none;
    background-image:linear-gradient(var(--border) 1px,transparent 1px),linear-gradient(90deg,var(--border) 1px,transparent 1px);
    background-size:64px 64px;opacity:.18;
    mask-image:radial-gradient(ellipse at 50% 0%,#000 20%,transparent 70%);
  }
  @keyframes drift{to{transform:translate(10vmax,8vmax) scale(1.15)}}

  /* ---------- Nav ---------- */
  nav{position:sticky;top:0;z-index:10;backdrop-filter:blur(16px);-webkit-backdrop-filter:blur(16px);background:rgba(0,0,0,.55);border-bottom:1px solid rgba(38,38,38,.6)}
  nav .wrap{display:flex;align-items:center;justify-content:space-between;height:68px}
  .logo{display:flex;align-items:center;gap:10px;font-weight:700;letter-spacing:-.02em}
  .logo__mark{width:30px;height:30px;border-radius:9px;background:var(--surface-2);border:1px solid var(--border);display:grid;place-items:center}
  .nav__links{display:flex;gap:28px;font-size:14px;color:var(--muted)}
  .nav__links a:hover{color:var(--text)}
  @media (max-width:720px){.nav__links{display:none}}

  /* ---------- Botões ---------- */
  .btn{display:inline-flex;align-items:center;gap:10px;padding:14px 24px;border-radius:999px;font-weight:600;font-size:15px;transition:transform .2s ease,background .2s ease,border-color .2s}
  .btn:active{transform:scale(.97)}
  .btn--primary{background:var(--text);color:#000}
  .btn--primary:hover{background:#fff;transform:translateY(-2px)}
  .btn--ghost{border:1px solid var(--border);color:var(--text);background:rgba(20,20,20,.6)}
  .btn--ghost:hover{border-color:#444;transform:translateY(-2px)}
  .btn--sm{padding:9px 18px;font-size:13px}

  /* ---------- Hero ---------- */
  .hero{padding:96px 0 80px;display:grid;grid-template-columns:1.1fr .9fr;gap:56px;align-items:center}
  @media (max-width:900px){.hero{grid-template-columns:1fr;text-align:center;padding-top:64px}.hero__cta{justify-content:center}.hero__phone{order:-1}}
  .pill{display:inline-flex;align-items:center;gap:8px;padding:6px 14px 6px 8px;border-radius:999px;border:1px solid var(--border);background:var(--surface);font-size:13px;color:var(--muted);margin-bottom:28px}
  .pill__dot{width:8px;height:8px;border-radius:50%;background:#34d399;box-shadow:0 0 12px #34d399;animation:pulse 2s infinite}
  @keyframes pulse{50%{opacity:.35}}
  h1{font-size:clamp(44px,7vw,80px);line-height:1.02;letter-spacing:-.045em;font-weight:800}
  .gradient-text{background:linear-gradient(90deg,var(--g1),var(--g2),var(--g3),var(--g4),var(--g1));background-size:300% 100%;-webkit-background-clip:text;background-clip:text;color:transparent;animation:shift 8s linear infinite}
  @keyframes shift{to{background-position:300% 0}}
  .hero__lead{margin:24px 0 36px;font-size:clamp(17px,2vw,20px);color:var(--muted);max-width:520px}
  @media (max-width:900px){.hero__lead{margin-inline:auto}}
  .hero__cta{display:flex;gap:14px;flex-wrap:wrap}

  /* ---------- Phone mockup ---------- */
  .hero__phone{display:flex;justify-content:center;perspective:1200px}
  .phone{
    width:290px;aspect-ratio:9/19.5;border-radius:46px;background:#000;position:relative;
    border:1px solid #2a2a2a;box-shadow:0 0 0 10px #0b0b0b,0 0 0 11px #222,0 50px 120px -20px rgba(66,133,244,.25);
    padding:22px 18px;display:flex;flex-direction:column;overflow:hidden;text-align:left;
    transform:rotateY(-8deg) rotateX(4deg);transition:transform .6s ease;
  }
  .phone:hover{transform:rotateY(0) rotateX(0)}
  .phone__notch{width:90px;height:24px;border-radius:20px;background:#0b0b0b;margin:0 auto 26px}
  .phone__time{font-size:54px;font-weight:300;letter-spacing:-.04em;line-height:1}
  .phone__date{font-size:13px;color:var(--muted);margin-top:6px}
  .widgets{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:26px}
  .widget{background:var(--surface-2);border:1px solid var(--border);border-radius:18px;padding:12px;font-size:11px;color:var(--muted)}
  .widget b{display:block;color:var(--text);font-size:15px;font-weight:600;margin-top:2px}
  .widget--wide{grid-column:span 2;display:flex;align-items:center;gap:10px}
  .widget__art{width:34px;height:34px;border-radius:10px;background:linear-gradient(135deg,var(--g2),var(--g3));flex-shrink:0}
  .bar{height:4px;border-radius:4px;background:#262626;margin-top:8px;overflow:hidden}
  .bar i{display:block;height:100%;width:78%;background:var(--text);border-radius:4px}
  .fab{margin-top:auto;align-self:center;position:relative;width:62px;height:62px;border-radius:50%;display:grid;place-items:center;background:var(--surface-2)}
  .fab::before{
    content:"";position:absolute;inset:-2px;border-radius:inherit;padding:2px;
    background:conic-gradient(from var(--a,0deg),var(--g1),var(--g2),var(--g3),var(--g4),var(--g1));
    -webkit-mask:linear-gradient(#000 0 0) content-box,linear-gradient(#000 0 0);-webkit-mask-composite:xor;mask-composite:exclude;
    animation:spin 4s linear infinite;
  }
  .fab::after{content:"";position:absolute;inset:-14px;border-radius:50%;background:conic-gradient(from var(--a,0deg),var(--g1),var(--g2),var(--g3),var(--g4),var(--g1));filter:blur(18px);opacity:.35;z-index:-1;animation:spin 4s linear infinite}
  @property --a{syntax:"<angle>";initial-value:0deg;inherits:false}
  @keyframes spin{to{--a:360deg}}

  /* ---------- Seções ---------- */
  section{padding:96px 0}
  .eyebrow{font-size:13px;font-weight:600;letter-spacing:.14em;text-transform:uppercase;color:var(--dim);margin-bottom:14px}
  h2{font-size:clamp(32px,4.5vw,52px);letter-spacing:-.035em;line-height:1.08;font-weight:700;max-width:720px}
  .section__lead{color:var(--muted);margin-top:16px;max-width:560px;font-size:17px}

  .features{display:grid;grid-template-columns:repeat(3,1fr);gap:16px;margin-top:56px}
  @media (max-width:900px){.features{grid-template-columns:1fr 1fr}}
  @media (max-width:600px){.features{grid-template-columns:1fr}}
  .feature{
    position:relative;padding:28px;border-radius:var(--radius);background:linear-gradient(180deg,var(--surface-2),var(--surface));
    border:1px solid var(--border);transition:transform .3s ease,border-color .3s;overflow:hidden;
  }
  .feature::after{content:"";position:absolute;inset:0;background:radial-gradient(400px circle at var(--mx,50%) var(--my,0%),rgba(255,255,255,.06),transparent 40%);opacity:0;transition:opacity .3s}
  .feature:hover{transform:translateY(-4px);border-color:#3a3a3a}
  .feature:hover::after{opacity:1}
  .feature__icon{width:44px;height:44px;border-radius:14px;display:grid;place-items:center;background:#000;border:1px solid var(--border);margin-bottom:20px}
  .feature h3{font-size:18px;font-weight:600;letter-spacing:-.01em;margin-bottom:8px}
  .feature p{color:var(--muted);font-size:15px}

  /* ---------- Planos ---------- */
  .plans{display:grid;grid-template-columns:repeat(2,minmax(0,380px));gap:20px;margin-top:56px;justify-content:center}
  @media (max-width:760px){.plans{grid-template-columns:1fr}}
  .plan{position:relative;padding:36px 32px;border-radius:var(--radius);background:var(--surface);border:1px solid var(--border)}
  .plan--featured{background:linear-gradient(var(--surface-2),var(--surface-2)) padding-box,linear-gradient(135deg,var(--g1),var(--g2),var(--g3),var(--g4)) border-box;border:1px solid transparent;box-shadow:0 30px 80px -30px rgba(155,114,203,.45)}
  .plan__badge{position:absolute;top:-13px;left:32px;font-size:12px;font-weight:600;padding:5px 12px;border-radius:999px;background:var(--text);color:#000}
  .plan__title{font-size:16px;font-weight:600;color:var(--muted)}
  .plan__price{font-size:46px;font-weight:800;letter-spacing:-.04em;margin:10px 0 6px}
  .plan__price span{font-size:16px;font-weight:500;color:var(--dim);margin-left:8px;letter-spacing:0}
  .plan__subtitle{color:var(--muted);font-size:15px;min-height:48px}
  .plan__list{list-style:none;margin-top:24px;padding-top:24px;border-top:1px solid var(--border);display:grid;gap:12px;font-size:14px}
  .plan__list li{display:flex;gap:10px;align-items:center}
  .plan__list li::before{content:"";width:18px;height:18px;border-radius:50%;flex-shrink:0;background:#1f1f1f url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%23ECECEC' stroke-width='3' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M5 12l5 5L20 7'/%3E%3C/svg%3E") center/11px no-repeat}
  .plans__note{text-align:center;color:var(--dim);font-size:14px;margin-top:28px}

  /* ---------- CTA final ---------- */
  .cta{border-radius:36px;border:1px solid var(--border);background:radial-gradient(600px circle at 50% 120%,rgba(66,133,244,.22),transparent 60%),var(--surface);padding:72px 32px;text-align:center}
  .cta h2{margin-inline:auto}
  .cta .section__lead{margin-inline:auto}
  .cta .hero__cta{justify-content:center;margin-top:36px}

  /* ---------- Footer ---------- */
  footer{padding:40px 0 56px;color:var(--dim);font-size:13px}
  footer .wrap{display:flex;justify-content:space-between;gap:16px;flex-wrap:wrap;align-items:center;border-top:1px solid var(--border);padding-top:32px}
  .status{display:inline-flex;align-items:center;gap:8px}
  .status i{width:7px;height:7px;border-radius:50%;background:var(--dim)}
  .status.ok i{background:#34d399;box-shadow:0 0 10px #34d399}
  .status.err i{background:#f87171}

  /* ---------- Reveal ---------- */
  .js .reveal{opacity:0;transform:translateY(24px);transition:opacity .8s ease,transform .8s cubic-bezier(.2,.7,.2,1)}
  .js .reveal.in{opacity:1;transform:none}
  @media (prefers-reduced-motion:reduce){*,*::before,*::after{animation:none!important;transition:none!important}.reveal{opacity:1;transform:none}}
</style>
</head>
<body>
<script>document.documentElement.classList.add("js")</script>
<div class="aurora"></div>
<div class="grid-bg"></div>

<nav>
  <div class="wrap">
    <a href="#" class="logo">
      <span class="logo__mark"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2.5" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg></span>
      Tessera
    </a>
    <div class="nav__links">
      <a href="#recursos">Recursos</a>
      <a href="#planos">Planos</a>
      <a href="${REPO_URL}" target="_blank" rel="noopener">GitHub</a>
    </div>
    <a class="btn btn--primary btn--sm" href="${RELEASES_URL}" target="_blank" rel="noopener">Baixar APK</a>
  </div>
</nav>

<main class="wrap">
  <header class="hero">
    <div class="reveal">
      <span class="pill"><span class="pill__dot"></span>Android 8.0 até Android 16</span>
      <h1>Sua tela inicial,<br><span class="gradient-text">sem ruído.</span></h1>
      <p class="hero__lead">Um launcher Android ultra-minimalista feito em Jetpack Compose. Preto AMOLED, widgets nativos e uma gaveta de apps que abre antes de você piscar.</p>
      <div class="hero__cta">
        <a class="btn btn--primary" href="${RELEASES_URL}" target="_blank" rel="noopener">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v12m0 0l-5-5m5 5l5-5M5 21h14"/></svg>
          Baixar grátis
        </a>
        <a class="btn btn--ghost" href="#recursos">Conhecer recursos</a>
      </div>
    </div>

    <div class="hero__phone reveal">
      <div class="phone" aria-hidden="true">
        <div class="phone__notch"></div>
        <div class="phone__time" id="clock">09:41</div>
        <div class="phone__date" id="date">sábado, 5 de dezembro</div>
        <div class="widgets">
          <div class="widget">Bateria<b>78%</b><div class="bar"><i></i></div></div>
          <div class="widget">Agenda<b>Reunião 14h</b></div>
          <div class="widget widget--wide"><span class="widget__art"></span><div>Tocando agora<b>Midnight City</b></div></div>
        </div>
        <div class="fab"><svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2.4" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg></div>
      </div>
    </div>
  </header>

  <section id="recursos">
    <p class="eyebrow reveal">Recursos</p>
    <h2 class="reveal">Tudo o que importa.<br>Nada do que distrai.</h2>
    <p class="section__lead reveal">Cada pixel foi pensado para ser rápido, legível e silencioso.</p>

    <div class="features">
      <div class="feature reveal">
        <div class="feature__icon"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 3a9 9 0 000 18z" fill="#ECECEC"/></svg></div>
        <h3>Monocromático AMOLED</h3>
        <p>Preto puro que economiza bateria, tipografia geométrica e ícones dessaturados direto na GPU.</p>
      </div>
      <div class="feature reveal">
        <div class="feature__icon"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg></div>
        <h3>Lupa com brilho Gemini</h3>
        <p>Um único botão flutuante que se expande com um gradiente animado para a busca completa.</p>
      </div>
      <div class="feature reveal">
        <div class="feature__icon"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="18" height="7" rx="2"/></svg></div>
        <h3>Widgets nativos</h3>
        <p>Hospede widgets de qualquer app, além de cards de bateria, agenda e mídia reordenáveis.</p>
      </div>
      <div class="feature reveal">
        <div class="feature__icon"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V5m0 0l-6 6m6-6l6 6"/></svg></div>
        <h3>Navegação vertical</h3>
        <p>Deslize para cima em qualquer lugar e use o índice A–Z para chegar a qualquer app.</p>
      </div>
      <div class="feature reveal">
        <div class="feature__icon"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2L4 14h7l-1 8 9-12h-7z"/></svg></div>
        <h3>Latência zero</h3>
        <p>Pacotes e ícones carregados em segundo plano com coroutines. A interface nunca espera.</p>
      </div>
      <div class="feature reveal">
        <div class="feature__icon"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#ECECEC" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="10" width="16" height="11" rx="3"/><path d="M8 10V7a4 4 0 018 0v3"/></svg></div>
        <h3>Privado por padrão</h3>
        <p>Sem anúncios e sem rastreadores. Licença Pro assinada criptograficamente (ECDSA P-256).</p>
      </div>
    </div>
  </section>

  <section id="planos">
    <p class="eyebrow reveal" style="text-align:center">Tessera Pro</p>
    <h2 class="reveal" style="margin-inline:auto;text-align:center">Apoie o projeto.<br>Desbloqueie o resto.</h2>
    <div class="plans reveal">${planCards}
    </div>
    <p class="plans__note reveal">A compra é feita dentro do app, com Pix ou cartão via Mercado Pago.</p>
  </section>

  <section>
    <div class="cta reveal">
      <h2>Pronto para uma tela mais calma?</h2>
      <p class="section__lead">Instale o APK, defina o Tessera como launcher padrão e pronto.</p>
      <div class="hero__cta">
        <a class="btn btn--primary" href="${RELEASES_URL}" target="_blank" rel="noopener">Baixar a última versão</a>
        <a class="btn btn--ghost" href="${REPO_URL}" target="_blank" rel="noopener">Ver no GitHub</a>
      </div>
    </div>
  </section>
</main>

<footer>
  <div class="wrap">
    <span>© ${year} Tessera Launcher</span>
    <span class="status" id="status"><i></i>Verificando API…</span>
  </div>
</footer>

<script>
  // Relógio do mockup
  (function () {
    var c = document.getElementById("clock"), d = document.getElementById("date");
    function tick() {
      var n = new Date();
      c.textContent = n.toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });
      d.textContent = n.toLocaleDateString("pt-BR", { weekday: "long", day: "numeric", month: "long" });
    }
    tick(); setInterval(tick, 15000);
  })();

  // Animação de entrada
  var io = new IntersectionObserver(function (entries) {
    entries.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add("in"); io.unobserve(e.target); } });
  }, { threshold: 0.01, rootMargin: "0px 0px -40px 0px" });
  document.querySelectorAll(".reveal").forEach(function (el, i) {
    el.style.transitionDelay = (i % 3) * 80 + "ms"; io.observe(el);
  });

  // Brilho que segue o cursor nos cards
  document.querySelectorAll(".feature").forEach(function (el) {
    el.addEventListener("pointermove", function (e) {
      var r = el.getBoundingClientRect();
      el.style.setProperty("--mx", (e.clientX - r.left) + "px");
      el.style.setProperty("--my", (e.clientY - r.top) + "px");
    });
  });

  // Status da API
  fetch("/api/plans").then(function (r) {
    var s = document.getElementById("status");
    s.className = "status " + (r.ok ? "ok" : "err");
    s.lastChild.textContent = r.ok ? "API online" : "API instável";
  }).catch(function () {
    var s = document.getElementById("status");
    s.className = "status err"; s.lastChild.textContent = "API offline";
  });
</script>
</body>
</html>`;
}
