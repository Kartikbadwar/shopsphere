# Put ShopSphere online (free or very cheap)

A live link is worth more than any screenshot. Two easy ways:

## Option A: One cheap server with Docker (simplest, everything works)
Use any small VPS (Oracle Cloud free tier, AWS Lightsail, DigitalOcean, Hetzner ~ 4 to 6 USD/month).

```bash
# on the server (Ubuntu): install Docker, then
git clone <your-repo-url> shopsphere && cd shopsphere
```
Create a file named `.env` next to `docker-compose.yml` and change the secrets:
```
JWT_SECRET=<run: openssl rand -base64 48>
ADMIN_PASSWORD=<a strong password>
CORS_ORIGINS=http://YOUR_SERVER_IP:3000
```
Then edit `docker-compose.yml` so the backend gets them (add under `backend: environment:`):
```
      JWT_SECRET: ${JWT_SECRET}
      ADMIN_PASSWORD: ${ADMIN_PASSWORD}
      CORS_ORIGINS: ${CORS_ORIGINS}
```
Start it: `docker compose up -d --build`. Open `http://YOUR_SERVER_IP:3000`.
Uploaded product images and the database live in Docker volumes, so they survive restarts.
For a real domain + HTTPS, put Caddy or Nginx Proxy Manager in front (Caddy gets a free certificate automatically).

## Option B: Split hosting (free tiers)
| Part | Where | Notes |
|---|---|---|
| Database | Aiven / Railway / PlanetScale-compatible MySQL | copy the JDBC URL |
| Redis | Upstash / Railway | or skip it: see below |
| Backend | Render / Railway (Docker deploy from `backend/`) | set the env vars below |
| Frontend | Vercel / Netlify | build command `npm run build`, output `dist` |

Backend environment variables:
```
DB_URL=jdbc:mysql://HOST:PORT/DBNAME?serverTimezone=UTC
DB_USERNAME=...        DB_PASSWORD=...
REDIS_HOST=...         REDIS_PORT=...
JWT_SECRET=<long random string>
ADMIN_PASSWORD=<strong password>
CORS_ORIGINS=https://your-frontend.vercel.app
```
Frontend environment variable (build time): `VITE_API_URL=https://your-backend.onrender.com`
Add a rewrite so deep links work: Vercel `vercel.json` -> `{ "rewrites": [{ "source": "/(.*)", "destination": "/" }] }`.

**Important for Option B:** free hosts often have no permanent disk, so uploaded images disappear on restart.
Either use image URLs (works everywhere) or switch `StorageService` to S3 / Cloudinary (a great "next feature" to build).

## Before you share the link
- [ ] Changed `JWT_SECRET` and `ADMIN_PASSWORD` (the defaults are public on GitHub!)
- [ ] `CORS_ORIGINS` is your real frontend address
- [ ] Opened the site in a private window and completed one order end to end
- [ ] Added the live link + GitHub link to the top of the README
