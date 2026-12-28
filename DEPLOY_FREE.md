# Deploy Eventify FREE (Render + TiDB Cloud)

This guide puts Eventify live on the internet at **zero cost**:

- **App:** Render free Web Service (Docker) — builds the WAR with Maven and runs it on Tomcat 10.1.
- **Database:** TiDB Cloud **Starter** (free, MySQL-compatible) — the app connects with the normal MySQL JDBC driver.

The app is served at the **root path** of your Render URL, e.g. `https://eventify-xxxx.onrender.com/`
(not `/eventify/`). The frontend uses relative API paths (`login`, `events`, `bookings`),
so the same build works locally under `/eventify/` and live at `/`.

You must create the accounts yourself with your own GitHub — nobody else can do that step for you.

---

## Step 1 — Create the free database (TiDB Cloud Starter)

1. Go to <https://tidbcloud.com> and sign up (GitHub login works).
2. Click **Create Cluster** → choose **Starter** (free) → pick a region near you → create.
   Wait until the cluster status is **Available**.
3. Open the cluster → **Connect** → note these values:
   - **Host:** something like `gateway01.ap-southeast-1.prod.aws.tidbcloud.com`
   - **Port:** `4000`
   - **User:** something like `xxxxxx.root` (keep the prefix before the dot)
   - **Password:** set/generate one and save it somewhere safe.
4. In the TiDB console open **SQL Editor** (or Chat2Query / SQL console), select your cluster,
   paste the whole contents of `eventify.sql`, and run it.
   This creates the `eventify` database, the tables, demo users, and sample events.
5. Build your JDBC URL exactly like this (TiDB requires TLS):

   ```
   jdbc:mysql://<HOST>:4000/eventify?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3
   ```

   Example:
   `jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/eventify?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3`

   `sslMode=VERIFY_IDENTITY` is the MySQL Connector/J parameter for a verified TLS connection,
   which TiDB Cloud requires. Do **not** use `useSSL=false` with TiDB.

## Step 2 — Push the enhanced code to GitHub

Render deploys from your GitHub repository, so commit and push this project first
(including `Dockerfile`, `render.yaml`, and `DEPLOY_FREE.md`). Never commit real passwords.

## Step 3 — Create the free web service (Render)

1. Go to <https://render.com> and sign up with GitHub.
2. **New +** → **Web Service** → connect your `Eventify-Java-Project` repository.
   (Or **New +** → **Blueprint** and let Render read `render.yaml` from the repo.)
3. Settings:
   - **Runtime / Environment:** Docker
   - **Instance Type:** Free
   - **Dockerfile Path:** `./Dockerfile`
4. Add these **Environment Variables** (from Step 1):

   | Key | Value |
   |---|---|
   | `EVENTIFY_DB_URL` | `jdbc:mysql://<HOST>:4000/eventify?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3` |
   | `EVENTIFY_DB_USER` | your TiDB user, e.g. `xxxxxx.root` |
   | `EVENTIFY_DB_PASSWORD` | your TiDB password |
   | `EVENTIFY_SMTP_USER` | Gmail address that sends OTP emails |
   | `EVENTIFY_SMTP_PASSWORD` | Gmail App Password (16 characters) |

   You do **not** set `PORT` — Render provides it automatically and the Dockerfile uses it.
5. Click **Create Web Service**. The first Docker build takes a few minutes
   (Maven downloads dependencies and runs the unit tests).
6. When the deploy is **Live**, open your URL, e.g. `https://eventify-xxxx.onrender.com/`.
   - Events on the home page now come from the TiDB database.
   - Login with a demo user (below), then book a ticket — it is saved in `registrations`.
   - Login as organizer to create a real event (saved with status `pending`).

## Demo logins (change these before sharing the link publicly!)

- `admin@eventify.com` / `admin123`
- `organizer@eventify.com` / `org123`
- `attendee@eventify.com` / `att123`

These are seeded by `eventify.sql`. On first login each demo password is automatically
upgraded from plain text to a PBKDF2 hash in the database. Still, anyone who knows these
demo passwords can log in to your live site, so change them in TiDB after deploying:
register your own account first, then update/delete the demo rows in the `users` table.

## Free-tier limits (honest list)

- **Render free web service sleeps after ~15 minutes without traffic.**
  The next visitor waits roughly a minute while it wakes up. This is normal for free hosting.
- Render free includes a monthly allowance of instance hours (enough for one always-on
  demo service in most months, but sleeping is what keeps it free).
- **TiDB Cloud Starter** is free within its quota (a few GiB of storage and a monthly
  Request Unit allowance — check your TiDB dashboard for the current numbers).
  A college demo will not come close to the limit.
- No custom domain, no guaranteed uptime — fine for a college review/demo link,
  not for a real business.

## Troubleshooting

- **Events list is empty / login fails with "Server connection failed":**
  check the three env vars in Render (host, port `4000`, `sslMode=VERIFY_IDENTITY`),
  and confirm `eventify.sql` actually ran in TiDB (`SHOW TABLES;` inside `eventify`).
- **Build fails on Render:** open the Render **Logs** tab; the Maven error is shown there.
  Test locally first with `mvn clean package`.
- **First page load is very slow:** the free service was asleep; wait ~1 minute and refresh.
- **"Only organizers and admins can create events":** log in with the organizer/admin
  demo account (or register choosing the Organizer role) before creating an event.
