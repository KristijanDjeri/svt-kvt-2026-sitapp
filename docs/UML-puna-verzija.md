# SitApp — UML arhitektura (puna verzija, ocena 10)

Dokument opisuje **kompletan** sistem **SitApp** prema specifikaciji KVT/SVT 2026 — sve funkcionalnosti K1–K10, G1–G3 i A1–A3.

**Trenutna faza implementacije: ocena 6 + 7** (K1, K2, K3, K5, K6, K9, A1, A2 + osnovne poruke).

---

## Draw.io verzija (preporučeno za SVT odbranu)

Svi dijagrami iz ovog dokumenta dostupni su i kao **draw.io fajl** koji možeš direktno otvarati i uređivati:

📁 **[`SitApp-UML.drawio`](SitApp-UML.drawio)**

### Kako otvoriti

| Način | Koraci |
|-------|--------|
| **draw.io desktop** | File → Open → izaberi `SitApp-UML.drawio` |
| **diagrams.net (web)** | Idi na [app.diagrams.net](https://app.diagrams.net) → Open Existing Diagram → Upload |
| **VS Code / Cursor** | Instaliraj ekstenziju **Draw.io Integration**, pa otvori fajl |

### Stranice (tabovi) u fajlu

| Tab | Sadržaj |
|-----|---------|
| 1. Komponentni dijagram | Angular, Spring Boot, WebSocket, audio mikroservis, baza, fajl sistem |
| 2. Deployment | Docker Compose, portovi |
| 3. Use Case | K1–K10, G1–G3, A1–A3 sa bojama ocena |
| 4. ER dijagram | Svih 11 tabela sa poljima i vezama |
| 5. Class dijagram | Backend slojevi (Controller → Service → Repository → Entity) |
| 6. Sekvenca - Login | K2 prijava korisnika |
| 7. Sekvenca - Poruke | K4 + K5 real-time (WebSocket) |
| 8. Sekvenca - Glas | K10 glasovna poruka + audio mikroservis |

Dijagrami u draw.io fajlu su **početna verzija** — slobodno ih pomeraj, boji i dopunjavaj za odbranu. Mermaid verzije ispod služe kao tekstualna alternativa i lako se sinhronizuju sa kodom.

### Export za rad / odbranu

U draw.io: **File → Export as → PNG / PDF / SVG**

---

## Legenda ocena u specifikaciji

| Boja | Minimalna ocena | Primeri |
|------|-------------------|---------|
| Žuta | 6 | K3, K6 |
| Crvena | 7 | K1, K2, K5, K9 |
| Zelena | 8 | K4 (reply, forward, reakcije) |
| Ljubičasta | 9 | K7, K8, grupe |
| Plava | 10 | K10, WebSocket, mikroservis, A3 grafici |

---

## 1. Komponentni dijagram

Prikazuje sve komponente sistema i veze između njih.

```mermaid
flowchart TB
    subgraph Klijent["Klijentski sloj"]
        FE["Angular Frontend<br/>TypeScript 17+"]
    end

    subgraph Backend["Glavni backend"]
        API["Spring Boot API<br/>Security · JPA · REST"]
        WS["WebSocket broker<br/>STOMP / SockJS"]
    end

    subgraph Mikroservis["Multimedijalni mikroservis"]
        AUDIO["Audio Service<br/>npr. FastAPI / Python"]
    end

    subgraph Skladiste["Skladištenje i spoljni servisi"]
        DB[("PostgreSQL")]
        FS["File System<br/>profilne i grupne slike"]
        AF["Audio Storage<br/>WebM / MP3 fajlovi"]
        MAIL["SMTP server<br/>MailHog u dev okruženju"]
    end

    FE -->|"REST /api<br/>JSON + JWT"| API
    FE -->|"SockJS /ws<br/>STOMP subscribe/publish"| WS
    WS --> API
    FE -->|"HTTP GET + Range header<br/>stream audio"| AUDIO
    API -->|"JDBC / Hibernate"| DB
    API -->|"upload / download"| FS
    API -->|"REST + shared secret<br/>upload / delete"| AUDIO
    AUDIO --> AF
    API -->|"JavaMail / SMTP"| MAIL
```

### Uloga svake komponente

| Komponenta | Odgovornost |
|------------|-------------|
| **Angular Frontend** | UI: auth, chat, grupe, profil, admin panel, snimanje glasa (MediaRecorder API) |
| **Spring Boot API** | Poslovna logika, autorizacija, perzistencija, pozivi ka audio servisu i email-u |
| **WebSocket broker** | Real-time obaveštavanje o novim porukama, statusima, reakcijama (ocena 10) |
| **Audio mikroservis** | Upload, streaming (Range requests), brisanje i autorizacija pristupa audio fajlovima (K10) |
| **PostgreSQL** | Korisnici, razgovori, poruke, grupe, reakcije, statusi, analitika |
| **File System** | Profilne slike korisnika, slike grupa |
| **SMTP** | Email pri odobrenju registracije, promeni lozinke (A1, K9) |

---

## 2. Dijagram raspoređivanja (deployment)

Kako se sistem pokreće u razvojnom okruženju (Docker Compose).

```mermaid
flowchart LR
    subgraph Host["Računar / server"]
        subgraph Docker
            PG[("PostgreSQL<br/>:5432")]
            MH["MailHog<br/>:1025 / :8025"]
            BE["Spring Boot<br/>:8080"]
            AU["Audio Service<br/>:8000"]
            FE["Angular dev server<br/>:4200"]
        end
    end

    Browser["Web browser"] --> FE
    Browser --> BE
    Browser --> AU
    FE --> BE
    BE --> PG
    BE --> MH
    BE --> AU
```

---

## 3. Dijagram slučajeva upotrebe (use case)

Tri tipa korisnika prema specifikaciji.

```mermaid
flowchart TB
    subgraph Aktori
        U((Registrovan<br/>korisnik))
        GA((Administrator<br/>grupe))
        SA((Administrator<br/>sistema))
    end

    subgraph Korisnik["K1–K10"]
        UC1[K1 Registracija]
        UC2[K2 Prijava / odjava]
        UC3[K3 Pretraga korisnika]
        UC4[K4 Poruke · reply · forward · reakcije]
        UC5[K5 Statusi isporuke]
        UC6[K6 Lista razgovora · starred]
        UC7[K7 Grupe]
        UC8[K8 Profil i about status]
        UC9[K9 Promena lozinke]
        UC10[K10 Glasovne poruke]
    end

    subgraph Grupa["G1–G3"]
        G1[G1 Upravljanje članovima]
        G2[G2 Ažuriranje grupe]
        G3[G3 Pozivni linkovi]
    end

    subgraph Admin["A1–A3"]
        A1[A1 Odobravanje registracije]
        A2[A2 Blokiranje korisnika]
        A3[A3 Analitika · Chart.js]
    end

    U --> UC1
    U --> UC2
    U --> UC3
    U --> UC4
    U --> UC5
    U --> UC6
    U --> UC7
    U --> UC8
    U --> UC9
    U --> UC10

    GA --> UC2
    GA --> UC4
    GA --> UC7
    GA --> G1
    GA --> G2
    GA --> G3

    SA --> UC2
    SA --> A1
    SA --> A2
    SA --> A3
```

---

## 4. ER dijagram — kompletan model baze

Svi entiteti potrebni za punu implementaciju (11 tabela).

```mermaid
erDiagram
    USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar first_name
        varchar last_name
        varchar phone UK
        varchar email UK
        varchar profile_picture
        varchar about
        enum role "USER | ADMIN"
        enum registration_status "PENDING | APPROVED | REJECTED"
        boolean blocked
        varchar block_reason
        timestamp block_date
        timestamp last_active
        timestamp created_at
    }

    CONVERSATION {
        bigint id PK
        enum type "DIRECT | GROUP"
        timestamp last_message_at
        timestamp created_at
    }

    CONVERSATION_PARTICIPANT {
        bigint id PK
        bigint conversation_id FK
        bigint user_id FK
    }

    MESSAGE {
        bigint id PK
        bigint conversation_id FK
        bigint sender_id FK
        text content
        enum type "TEXT | VOICE | SYSTEM"
        bigint reply_to_id FK
        bigint forwarded_from_id FK
        varchar audio_file_id
        int audio_duration_seconds
        timestamp created_at
    }

    MESSAGE_STATUS {
        bigint id PK
        bigint message_id FK
        bigint user_id FK
        enum status "SENT | DELIVERED | READ"
    }

    MESSAGE_REACTION {
        bigint id PK
        bigint message_id FK
        bigint user_id FK
        varchar emoji
    }

    STARRED_MESSAGE {
        bigint id PK
        bigint user_id FK
        bigint message_id FK
        timestamp starred_at
    }

    GROUP {
        bigint id PK
        varchar name
        varchar description
        varchar picture
        bigint conversation_id FK
        bigint created_by FK
    }

    GROUP_MEMBER {
        bigint id PK
        bigint group_id FK
        bigint user_id FK
        enum role "MEMBER | ADMIN"
    }

    GROUP_INVITE_LINK {
        bigint id PK
        bigint group_id FK
        varchar token UK
        boolean active
        timestamp created_at
    }

    USER ||--o{ CONVERSATION_PARTICIPANT : "učestvuje"
    CONVERSATION ||--|{ CONVERSATION_PARTICIPANT : "ima"
    CONVERSATION ||--o{ MESSAGE : "sadrži"
    USER ||--o{ MESSAGE : " šalje"
    MESSAGE ||--o| MESSAGE : "reply_to"
    MESSAGE ||--o| MESSAGE : "forwarded_from"
    MESSAGE ||--o{ MESSAGE_STATUS : "status po korisniku"
    USER ||--o{ MESSAGE_STATUS : " prima"
    MESSAGE ||--o{ MESSAGE_REACTION : " reakcije"
    USER ||--o{ MESSAGE_REACTION : " dodaje"
    USER ||--o{ STARRED_MESSAGE : " sačuvane"
    MESSAGE ||--o{ STARRED_MESSAGE : " označene"
    CONVERSATION ||--|| GROUP : " predstavlja"
    USER ||--o{ GROUP : " kreira"
    GROUP ||--o{ GROUP_MEMBER : " članovi"
    USER ||--o{ GROUP_MEMBER : " pripada"
    GROUP ||--o{ GROUP_INVITE_LINK : " linkovi"
```

### Napomene o entitetima

- **USER.registration_status** — K1/A1: korisnik se ne može prijaviti dok admin ne odobri (`APPROVED`).
- **CONVERSATION.type** — `DIRECT` za 1-na-1, `GROUP` za grupni chat (K7).
- **MESSAGE.type** — `SYSTEM` za automatske poruke pri promeni naziva grupe (G2).
- **MESSAGE_STATUS** — jedan red po (poruka, primalac); omogućava K5 (kvačice).
- **MESSAGE_REACTION** — unique na `(message_id, user_id, emoji)`; više korisnika može reagovati (K4).
- **GROUP.conversation_id** — svaka grupa ima sopstveni `Conversation` za poruke.

---

## 5. Dijagram klasa — backend slojevi (Spring Boot)

Pojednostavljen prikaz paketa, ne svih metoda.

```mermaid
classDiagram
    direction TB

    class AuthController
    class UserController
    class ConversationController
    class MessageController
    class GroupController
    class AdminController
    class FileController

    class AuthService
    class UserService
    class ConversationService
    class MessageService
    class GroupService
    class AdminService
    class EmailService
    class AudioServiceClient

    class UserRepository
    class ConversationRepository
    class MessageRepository
    class GroupRepository

    class User
    class Conversation
    class Message
    class Group

    class JwtAuthFilter
    class SecurityConfig
    class WebSocketConfig

    AuthController --> AuthService
    UserController --> UserService
    ConversationController --> ConversationService
    MessageController --> MessageService
    GroupController --> GroupService
    AdminController --> AdminService

    AuthService --> UserRepository
    UserService --> UserRepository
    ConversationService --> ConversationRepository
    MessageService --> MessageRepository
    GroupService --> GroupRepository
    AdminService --> UserRepository
    MessageService --> AudioServiceClient
    AuthService --> EmailService

    UserRepository --> User
    ConversationRepository --> Conversation
    MessageRepository --> Message
    GroupRepository --> Group

    JwtAuthFilter ..> AuthService : validira JWT
    SecurityConfig ..> JwtAuthFilter
    WebSocketConfig ..> MessageService : push poruka
```

---

## 6. Dijagram stanja — status isporuke poruke (K5)

```mermaid
stateDiagram-v2
    [*] --> SENT : pošiljalac pošalje poruku
    SENT --> DELIVERED : primalac primi preko WebSocket-a
    DELIVERED --> READ : primalac otvori razgovor i pročita
    READ --> [*]

    note right of SENT : jedna kvačica
    note right of DELIVERED : dve kvačice
    note right of READ : dve obojene kvačice
```

---

## 7. Dijagrami sekvence

### 7.1 Registracija i odobrenje (K1 + A1)

```mermaid
sequenceDiagram
    actor K as Korisnik
    actor A as Admin sistema
    participant FE as Angular
    participant API as Spring Boot
    participant DB as PostgreSQL
    participant MAIL as SMTP

    K->>FE: popuni registracionu formu
    FE->>API: POST /api/auth/register
    API->>DB: INSERT user (status = PENDING)
    API-->>FE: 201 "Zahtev poslat"
    FE-->>K: "Čekajte odobrenje admina"

    A->>FE: otvori listu pending korisnika
    FE->>API: GET /api/admin/registrations
    API->>DB: SELECT users WHERE status = PENDING
    API-->>FE: lista zahteva

    A->>FE: klikne Odobri
    FE->>API: POST /api/admin/registrations/{id}/approve
    API->>DB: UPDATE status = APPROVED
    API->>MAIL: pošalji email korisniku
    MAIL-->>K: "Registracija odobrena"
    API-->>FE: 200 OK
```

### 7.2 Prijava i odjava (K2)

```mermaid
sequenceDiagram
    actor K as Korisnik
    participant FE as Angular
    participant API as Spring Boot
    participant DB as PostgreSQL

    K->>FE: username + password
    FE->>API: POST /api/auth/login
    API->>DB: SELECT user
    API->>API: proveri APPROVED i !blocked
    API->>API: BCrypt + generiši JWT
    API->>DB: UPDATE last_active
    API-->>FE: { token, user }
    FE->>FE: localStorage + AuthGuard

    K->>FE: klikne Odjavi se
    FE->>FE: obriši token
    FE-->>K: redirect na login
```

### 7.3 Pretraga korisnika (K3)

```mermaid
sequenceDiagram
    actor K as Korisnik
    participant FE as Angular
    participant API as Spring Boot
    participant DB as PostgreSQL

    K->>FE: unese kriterijum + filtere
    FE->>API: GET /api/users/search?q=...&hasPhoto=true&activeSince=...
    API->>DB: SELECT sa LIKE i filterima
    API-->>FE: lista korisnika
    FE-->>K: prikaže rezultate

    K->>FE: klikne korisnika
    FE->>API: POST /api/conversations { participantId }
    API->>DB: nađi ili kreiraj DIRECT conversation
    API-->>FE: conversation
    FE-->>K: otvori chat
```

### 7.4 Slanje poruke — real-time (K4 + K5 + ocena 10)

```mermaid
sequenceDiagram
    actor S as Pošiljalac
    actor R as Primalac
    participant FE_S as Angular (pošiljalac)
    participant FE_R as Angular (primalac)
    participant API as Spring Boot
    participant WS as WebSocket STOMP
    participant DB as PostgreSQL

    S->>FE_S: ukuca poruku, Pošalji
    FE_S->>API: POST /api/conversations/{id}/messages
    API->>DB: INSERT message
    API->>DB: INSERT message_status (SENT) za svakog primaoca
    API->>WS: publish /topic/conversation/{id}
    WS-->>FE_S: nova poruka
    WS-->>FE_R: nova poruka
    FE_R->>API: PATCH status → DELIVERED
    API->>WS: publish status update
    WS-->>FE_S: DELIVERED (dve kvačice)

    R->>FE_R: otvori razgovor
    FE_R->>API: PATCH status → READ
    API->>WS: publish status update
    WS-->>FE_S: READ (obojene kvačice)
```

### 7.5 Reply, forward i emoji reakcija (K4)

```mermaid
sequenceDiagram
    actor K as Korisnik
    participant FE as Angular
    participant API as Spring Boot
    participant DB as PostgreSQL

    Note over K,DB: Reply
    K->>FE: Reply na poruku #42
    FE->>API: POST /messages { content, replyToId: 42 }
    API->>DB: INSERT sa reply_to_id = 42

    Note over K,DB: Forward
    K->>FE: Forward poruku u drugi chat
    FE->>API: POST /messages { content, forwardedFromId: 42, conversationId }
    API->>DB: INSERT sa forwarded_from_id = 42

    Note over K,DB: Reakcija
    K->>FE: klikne 👍 na poruku
    FE->>API: POST /messages/{id}/reactions { emoji: "👍" }
    API->>DB: INSERT message_reaction
    API-->>FE: ažurirani broj reakcija
```

### 7.6 Glasovna poruka (K10)

```mermaid
sequenceDiagram
    actor K as Korisnik
    participant FE as Angular
    participant API as Spring Boot
    participant AU as Audio mikroservis
    participant FS as Audio Storage
    participant WS as WebSocket

    K->>FE: snimi glas (MediaRecorder API)
    FE->>API: POST /api/conversations/{id}/messages/voice (multipart)
    API->>AU: POST /api/audio/upload + metadata
    AU->>FS: sačuvaj .webm + .meta.json
    AU-->>API: { fileId, duration }
    API->>API: INSERT message (type=VOICE, audioFileId)
    API->>WS: publish nova glasovna poruka
    WS-->>FE: prikaži audio plejer

    K->>FE: klikne Play
    FE->>AU: GET /api/audio/{fileId} (Range: bytes=0-)
    AU->>FS: učitaj chunk
    AU-->>FE: 206 Partial Content
    FE->>FE: reprodukuj + progress bar
```

### 7.7 Kreiranje grupe i pozivni link (K7 + G3)

```mermaid
sequenceDiagram
    actor K as Korisnik
    participant FE as Angular
    participant API as Spring Boot
    participant DB as PostgreSQL

    K->>FE: unese naziv, opis, izabere članove
    FE->>API: POST /api/groups
    API->>DB: INSERT conversation (type=GROUP)
    API->>DB: INSERT group + group_members
    API->>DB: INSERT conversation_participants
    API-->>FE: group + conversation

    K->>FE: Generiši pozivni link
    FE->>API: POST /api/groups/{id}/invite-link
    API->>DB: INSERT group_invite_link (token)
    API-->>FE: URL sa tokenom

    actor N as Novi korisnik
    N->>FE: otvori invite URL
    FE->>API: POST /api/invites/{token}/join
    API->>DB: INSERT group_member + participant
    API-->>FE: uspešno pridružen
```

### 7.8 Promena lozinke (K9)

```mermaid
sequenceDiagram
    actor K as Korisnik
    participant FE as Angular
    participant API as Spring Boot
    participant DB as PostgreSQL
    participant MAIL as SMTP

    K->>FE: stara lozinka + nova (2x)
    FE->>API: PUT /api/users/me/password
    API->>DB: SELECT user
    API->>API: BCrypt provera stare lozinke
    API->>DB: UPDATE password (hash)
    API->>MAIL: email "Lozinka promenjena"
    MAIL-->>K: potvrda na email
    API-->>FE: 200 OK
```

### 7.9 Admin analitika (A3)

```mermaid
sequenceDiagram
    actor A as Admin sistema
    participant FE as Angular + Chart.js
    participant API as Spring Boot
    participant DB as PostgreSQL

    A->>FE: izabere opseg datuma i nivo (dnevni/nedeljni/...)
    FE->>API: GET /api/admin/analytics?from=...&to=...&granularity=...
    API->>DB: agregacioni upiti (COUNT users, messages, groups)
    API->>DB: top korisnici/grupe po broju poruka
    API-->>FE: AnalyticsDto
    FE->>FE: Chart.js render grafikona
    FE-->>A: prikaže dashboard
```

---

## 8. Komunikacioni kanali — kompletna tabela

| Od | Do | Protokol | Svrha | Funkcionalnost |
|----|-----|----------|-------|----------------|
| Angular | Spring Boot | REST `/api/*` | JSON, JWT u header-u | Auth, korisnici, poruke, grupe, admin |
| Angular | Spring Boot | WebSocket STOMP | `/ws`, topic `/topic/conversation/{id}` | Real-time poruke, statusi, reakcije (ocena 10) |
| Angular | Spring Boot | HTTP GET (polling) | Alternativa WebSocket-u | Do ocene 9 — provera novih poruka |
| Spring Boot | PostgreSQL | JDBC / Hibernate | SQL | Sva perzistentna stanja |
| Spring Boot | File System | `java.nio.file` / MultipartFile | Binarni fajlovi | Profilne slike (K1, K8), slike grupa (K7) |
| Spring Boot | Audio mikroservis | REST + `X-Audio-Secret` | Upload / delete | Glasovne poruke (K10) |
| Angular | Audio mikroservis | HTTP GET + `Range` | Streaming 206 Partial | Reprodukcija glasa u plejeru (K10) |
| Spring Boot | SMTP / MailHog | JavaMailSender | Email | Odobrenje registracije (A1), promena lozinke (K9) |

---

## 9. Mapiranje svih funkcionalnosti

| ID | Funkcionalnost | Ocena | Ključni entiteti / komponente |
|----|----------------|-------|-------------------------------|
| K1 | Registracija korisnika | 7 | USER, File System (slika) |
| K2 | Prijava / odjava | 7 | JWT, Spring Security |
| K3 | Pretraga korisnika | 6 | USER, CONVERSATION |
| K4 | Poruke, reply, forward, reakcije | 8 | MESSAGE, MESSAGE_REACTION |
| K5 | Statusi isporuke | 7 | MESSAGE_STATUS, WebSocket |
| K6 | Lista razgovora, starred | 6 | CONVERSATION, STARRED_MESSAGE |
| K7 | Grupe | 9 | GROUP, GROUP_MEMBER |
| K8 | Profil i about | 9 | USER (about, profilePicture) |
| K9 | Promena lozinke | 7 | USER, SMTP |
| K10 | Glasovne poruke | 10 | MESSAGE (VOICE), Audio mikroservis |
| G1 | Upravljanje članovima | 9 | GROUP_MEMBER |
| G2 | Ažuriranje grupe | 9 | GROUP, MESSAGE (SYSTEM) |
| G3 | Pozivni linkovi | 9 | GROUP_INVITE_LINK |
| A1 | Odobravanje registracije | 7 | USER.registrationStatus, SMTP |
| A2 | Blokiranje korisnika | 7 | USER.blocked, blockReason |
| A3 | Analitika | 10 | SQL agregacije, Chart.js |

---

## 10. Struktura projekta (ciljana, ocena 10)

```
XVT-v2/
├── backend/                 Spring Boot
│   └── src/main/java/.../
│       ├── config/          Security, WebSocket, CORS
│       ├── controller/      REST endpointi
│       ├── service/         Poslovna logika
│       ├── repository/      Spring Data JPA
│       ├── model/entity/    JPA entiteti
│       ├── model/enums/     DeliveryStatus, MessageType, ...
│       ├── dto/             Request/Response objekti
│       └── security/        JWT filter, UserDetails
├── frontend/                Angular 17+
│   └── src/app/
│       ├── auth/            login, register
│       ├── chat/            razgovori, poruke
│       ├── groups/          grupe, invite
│       ├── profile/         profil, lozinka
│       └── admin/           registracije, analitika
├── audio-service/           FastAPI mikroservis (K10)
├── docs/
│   ├── UML-puna-verzija.md  arhitektura (Mermaid)
│   └── SitApp-UML.drawio    isto u draw.io formatu
├── docker-compose.yml       PostgreSQL, MailHog, servisi
└── README.md
```

---

## Alati za pregled i export

- [mermaid.live](https://mermaid.live) — export dijagrama u PNG/SVG za rad
- draw.io / StarUML — za finalnu verziju na odbrani ako profesor traži klasičan UML alat
- Cursor / VS Code — Mermaid preview za `docs/*.md`

---

## Veza između dva UML dokumenta

| Dokument | Obuhvat | Kada koristiti |
|----------|---------|----------------|
| **`UML-puna-verzija.md`** | Ceo sistem (ocena 10) | Plan, odbrana, SVT dokumentacija |
| **[`SitApp-UML.drawio`](SitApp-UML.drawio)** | Isto, editable format | draw.io, export PNG/PDF za rad |

Kako implementacija napreduje, ovaj dokument možeš dopunjavati napomenama šta je **već urađeno** (trenutno: faza ocena 6+7).
