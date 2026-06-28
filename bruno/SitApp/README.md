# SitApp — Bruno API kolekcija

Kolekcija za testiranje celog backend API-ja (ocene 6–10).

## Kako otvoriti u Bruno

Bruno **ne koristi Postman JSON import** — otvara kolekcije kao folder:

1. Instaliraj [Bruno](https://www.usebruno.com/)
2. **Open Collection** → izaberi folder `bruno/SitApp` iz ovog repoa
3. Gore desno izaberi environment **Local**
4. Pokreni Docker + backend (vidi ispod)

## Pre pokretanja

```bash
# Terminal 1 — infrastruktura (PostgreSQL + MailHog + audio-service)
docker compose up -d

# Terminal 2 — backend
cd backend
./mvnw spring-boot:run
```

| Servis | URL |
|--------|-----|
| Backend API | http://localhost:8080 |
| Audio mikroservis | http://localhost:8000 |
| MailHog UI | http://localhost:8025 |
| Dev admin | `admin` / `admin123` |

Za glasovne poruke (K10) audio-service **mora** biti pokrenut (`docker compose up -d`).

## Struktura kolekcije

| Folder | Sadržaj |
|--------|---------|
| `00 - Health` | Health check (backend) |
| `01 - Auth` | K1 registracija, K2 login |
| `02 - Admin` | A1 odobravanje/odbijanje, A2 blokiranje, A3 analitika |
| `03 - Users` | K3 pretraga, K8 profil, K9 lozinka |
| `04 - Conversations` | K3 start razgovora, K6 lista |
| `05 - Messages` | K4 poruke/reply/reakcije/glas, K5 statusi, K6 star |
| `06 - Starred` | K6 lista sačuvanih poruka |
| `07 - Groups` | K7, G1, G2, G3 |
| `08 - Invites` | G3 join preko tokena |
| `09 - Audio` | Health check audio mikroservisa |
| `99 - Test Flow` | E2E vodič |

## Environment varijable (Local)

| Varijabla | Opis |
|-----------|------|
| `baseUrl` | http://localhost:8080 |
| `audioServiceUrl` | http://localhost:8000 |
| `adminToken` | JWT nakon Login Admin |
| `userToken` | JWT nakon Login User |
| `pendingUserId` | ID PENDING korisnika |
| `participantId` | ID korisnika za chat/pretragu |
| `conversationId` | ID razgovora |
| `groupId` | ID grupe |
| `messageId` | ID poslednje poruke |
| `inviteToken` | Token pozivnog linka |
| `afterMessageId` | Za polling (legacy API test) |

## Preporučen E2E red

Detaljan vodič: **99 - Test Flow → E2E Flow Guide**.

Kratak pregled:

1. Health Check (backend + audio)
2. Register → Login Admin → Approve → Login User
3. Start Conversation → Send Message → statusi (Delivered/Read)
4. Add Reaction, Star Message, Search Messages
5. Create Group → Get Group → Generate Invite Link
6. Get/Update Profile (K8)
7. Send Voice Message (K10) — zahteva audio-service
8. Get Analytics (A3) — kao admin

## Assets

| Fajl | Upotreba |
|------|----------|
| `assets/profile.jpg` | Registracija (K1), profil (K8) |
| `assets/voice.webm` | Glasovna poruka (K10) — 1s test snimak |

## Napomene

- Ako registracija padne sa **409**, promeni `testUsername` / `testEmail` u environment-u
- Posle **Change Password**, ažuriraj `testPassword` na `newpassword123`
- **Poll New Messages** testira REST API; u Angular UI-u je zamenjen WebSocket-om
- Glasovne poruke: backend uploaduje na audio-service; stream sa `:8000` ide direktno iz frontenda
- Negativni testovi (`should fail`) služe za proveru validacija

## Svi endpointi

| Metoda | URL | Auth |
|--------|-----|------|
| GET | /api/health | — |
| POST | /api/auth/register | — |
| POST | /api/auth/login | — |
| GET | /api/admin/registrations | ADMIN |
| POST | /api/admin/registrations/{id}/approve | ADMIN |
| POST | /api/admin/registrations/{id}/reject | ADMIN |
| GET | /api/admin/users | ADMIN |
| POST | /api/admin/users/{id}/block | ADMIN |
| GET | /api/admin/analytics | ADMIN |
| GET | /api/users/search | JWT |
| GET | /api/users/me | JWT |
| PATCH | /api/users/me | JWT |
| PATCH | /api/users/me/password | JWT |
| GET | /api/conversations | JWT |
| POST | /api/conversations | JWT |
| GET | /api/conversations/{id}/messages | JWT |
| POST | /api/conversations/{id}/messages | JWT |
| POST | /api/conversations/{id}/messages/voice | JWT |
| PATCH | /api/conversations/{id}/messages/{id}/status | JWT |
| POST/DELETE | /api/conversations/{id}/messages/{id}/reactions | JWT |
| POST/DELETE | /api/conversations/{id}/messages/{id}/star | JWT |
| GET | /api/starred-messages | JWT |
| POST | /api/groups | JWT |
| GET | /api/groups/by-conversation/{id} | JWT |
| PATCH | /api/groups/{id} | JWT |
| POST/DELETE/PATCH | /api/groups/{id}/members/... | JWT |
| GET/POST/DELETE | /api/groups/{id}/invite-link | JWT |
| GET/POST | /api/invites/{token} | JWT |
| GET | /api/profile-pictures/{filename} | — |
| GET | /api/group-pictures/{filename} | — |

Audio mikroservis (interno / direktno):

| Metoda | URL | Auth |
|--------|-----|------|
| GET | /api/health | — |
| POST | /api/audio/upload | X-Internal-Secret |
| GET | /api/audio/{fileId} | Bearer JWT |
| DELETE | /api/audio/{fileId} | X-Internal-Secret |
