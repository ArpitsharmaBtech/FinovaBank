FINOVA - DOCKER DEPLOY (ek command me sab chalu)
================================================
Isme MySQL + Backend + Frontend sab hai. Java/Node/MySQL alag install nahi karna.
Chahiye: Docker Desktop (ya Docker + compose). Pehli baar build ke liye internet.

STEP 1 - .env FILE EDIT KARO (Notepad me)
   MAIL_PASSWORD= ke aage NAYA Gmail App Password likho (16 letters, bina space).
   Baaki sab pehle se bhara hai. Manager ka login bhi .env me likha hai
   (FINOVA_MANAGER_EMAIL / FINOVA_MANAGER_PASSWORD).

STEP 2 - RUN (is folder me, jahan docker-compose.yml hai)
       docker compose up -d --build
   Pehli baar 5-10 minute lagte hain.

STEP 3 - KHOLO:  http://localhost:3000
   Login page -> "Bank Manager" tab -> .env wala email/password.

USEFUL COMMANDS
   docker compose logs -f backend   -> log dekho. Dhundo: "EMAIL MODE: REAL (SMTP)" aur "Started FinovaApplication"
   docker compose ps                -> services chal rahi hain?
   docker compose down              -> band (data safe)
   docker compose down -v           -> band + DATABASE BHI DELETE
   docker compose up -d --build     -> .env/code badalne ke baad dobara

NOTE: FINOVA_MANAGER_* sirf pehli baar (khali database me) manager banata hai.
      Baad me .env badalne se password nahi badalta. Badalna ho to: docker compose down -v

SERVER (VPS) PAR
   1. Pura folder server par upload karo, Docker install karo
   2. .env edit, phir: docker compose up -d --build
   3. Firewall me port 3000 kholo -> http://SERVER_IP:3000

HTTPS (domain ke saath; asli use ke liye zaroori)
   1. Domain ka A record server IP par lagao
   2. .env me  DOMAIN=tumhara-domain.com
   3. docker compose --profile https up -d --build
   4. https://tumhara-domain.com  (certificate apne aap banta hai)
   5. Firewall me port 3000 band rakho; sirf 80 aur 443 kholo

SECURITY
   - .env file kisi ko mat bhejna / GitHub par mat daalna
   - Purana Gmail App Password revoke karo; naya hi .env me use karo
   - Prod me sample customers nahi bante; customers khud register karte hain
   - Gmail ek din me ~500 emails tak bhejta hai; zyada users par SendGrid/SES SMTP lagao
