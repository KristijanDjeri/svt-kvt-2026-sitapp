# Projektni zadatak: SVT i KVT

Student: SR 41/2023

---

# SitApp

WhatsApp-slična aplikacija za razmenu poruka — projekat KVT/SVT 2026.

## Obuhvat funkcionalnosti (ocene 6–10)

| ID | Funkcionalnost | Ocena |
|----|----------------|-------|
| K1 | Registracija korisnika (admin odobrava) | 7 |
| K2 | Prijava / odjava | 7 |
| K3 | Pretraga korisnika, pokretanje razgovora | 6 |
| K4 | Poruke: tekst, reply, forward, reakcije, pretraga | 8 |
| K5 | Statusi isporuke (poslato / isporučeno / pročitano) | 7 |
| K6 | Lista razgovora, nepročitane poruke, starred | 6 |
| K7 | Kreiranje grupe | 9 |
| K8 | Uređivanje profila (about, slika) | 9 |
| K9 | Promena lozinke + email | 7 |
| K10 | Glasovne poruke (audio mikroservis) | 10 |
| G1 | Upravljanje članovima grupe | 9 |
| G2 | Ažuriranje grupe + sistemske poruke | 9 |
| G3 | Pozivni linkovi za pridruživanje | 9 |
| A1 | Admin: odobravanje registracije + email | 7 |
| A2 | Admin: blokiranje korisnika | 7 |
| A3 | Admin: analitika (SQL agregacije + Chart.js) | 10 |

**Real-time:** WebSocket STOMP/SockJS (`/ws`, topic `/topic/conversation/{id}`) — polling je uklonjen iz chata.

## Arhitektura

```
Angular (4200)  ──REST/JWT──►  Spring Boot (8080)  ──JDBC──►  PostgreSQL (5432)
       │                              │
       │                              ├──► MailHog SMTP (1025/8025)
       │                              └──► Audio mikroservis (8000)  [upload preko backend-a]
       │
       └──────HTTP GET + Range + JWT────►  Audio mikroservis (8000)  [stream glasa]
```

- **Conversation** = zajednički model za DIRECT i GROUP poruke
- **Group** = metapodaci grupe + veza ka `conversation_id`
- **group_members** = uloge MEMBER | ADMIN (odvojeno od `conversation_participants`)

## Struktura projekta

```
├── backend/           Spring Boot 3.5, Java 17, JPA, Flyway, JWT
├── frontend/          Angular 17+ (standalone komponente)
├── audio-service/     FastAPI mikroservis za glasovne poruke (K10)
├── bruno/SitApp/      Bruno API kolekcija za testiranje
├── docs/              UML dijagrami (Mermaid + draw.io)
├── docker-compose.yml PostgreSQL + MailHog + audio-service
└── ProjekatKVT2026.pdf
```

## Brzi start

### 1. Infrastruktura

```bash
docker compose up -d
```

| Servis | URL / port |
|--------|------------|
| PostgreSQL | `localhost:5432` (db/user/pass: `sitapp`) |
| MailHog UI | http://localhost:8025 |
| Audio mikroservis | http://localhost:8000 |

Provera audio servisa:

```bash
curl http://localhost:8000/api/health
```

### 2. Backend

Potrebna je **Java 17**.

```bash
cd backend
./mvnw spring-boot:run
```

| Endpoint | URL |
|----------|-----|
| Health check | http://localhost:8080/api/health |
| WebSocket (SockJS) | http://localhost:8080/ws |

Dev admin nalog (kreira se pri prvom pokretanju):

| Polje | Vrednost |
|-------|----------|
| Username | `admin` |
| Password | `admin123` |

### 3. Frontend

Potreban je **Node.js 18+**.

```bash
cd frontend
npm install
npm start
```

| Aplikacija | URL |
|------------|-----|
| Angular UI | http://localhost:4200 |

**Sign in** (dev admin): `admin` / `admin123`

## Rute u aplikaciji

| Ruta | Opis |
|------|------|
| `/chat` | Lista razgovora |
| `/chat/:conversationId` | Razgovor (poruke, reply, forward, reakcije, glas, grupe) |
| `/starred` | Sačuvane poruke |
| `/profile` | Uređivanje profila (K8) |
| `/users/:userId` | Javni profil korisnika — about vidljiv drugima (K8) |
| `/admin` | Admin panel (A1, A2, A3) |
| `/invite/:token` | Pridruživanje grupi preko linka (G3) |

## API — pregled novijih endpointa

| Metoda | URL | Opis |
|--------|-----|------|
| GET/PATCH | `/api/users/me` | Profil (K8) |
| POST/PATCH/DELETE | `/api/groups/...` | Grupe, članovi, invite (K7, G1–G3) |
| GET/POST | `/api/invites/{token}` | Pozivni linkovi (G3) |
| POST | `/api/conversations/{id}/messages/voice` | Glasovna poruka (K10) |
| DELETE | `/api/conversations/{id}/messages/{messageId}` | Brisanje poruke + audio (K10) |
| GET | `/api/admin/analytics` | Analitika (A3) |
| GET | `/api/admin/users/blocked` | Blokirani korisnici (A2) |
| POST | `/api/admin/users/{id}/unblock` | Uklanjanje blokade (A2) |
| GET | `/api/users/{userId}/profile` | Javni profil (K8) |

Kompletan spisak i Bruno requesti: [`bruno/SitApp/README.md`](bruno/SitApp/README.md).

## WebSocket (real-time)

- Endpoint: `http://localhost:8080/ws` (SockJS)
- CONNECT header: `Authorization: Bearer {token}`
- Subscribe: `/topic/conversation/{conversationId}`
- Emituje se pri: nova poruka, status, reakcija, sistemska poruka

## Testiranje API-ja (Bruno)

1. Instaliraj [Bruno](https://www.usebruno.com/)
2. **Open Collection** → folder `bruno/SitApp`
3. Environment: **Local**
4. Pokreni Docker + backend, zatim requeste po folderima ili E2E vodič u `99 - Test Flow`

## Dokumentacija

- [`docs/UML-puna-verzija.md`](docs/UML-puna-verzija.md) — arhitektura (Mermaid)
- [`docs/SitApp-UML.drawio`](docs/SitApp-UML.drawio) — isto u draw.io formatu
- [`ProjekatKVT2026.pdf`](ProjekatKVT2026.pdf) — zvanična specifikacija
