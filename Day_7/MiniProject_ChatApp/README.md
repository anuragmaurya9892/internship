# Live Multi-Client Terminal Chat App (Internet & Cloud Deploy Guide)

Chat live in the terminal with friends **anywhere over the Internet** using pure Java TCP sockets (`ServerSocket` + `Socket`).

- **Server:** Runs 24/7 on **Railway**, **Fly.io**, **Docker**, or any **Cloud VM** (or locally on your PC).
- **Friends:** Only need **one file**: `ChatClient.java` + Java 11+ (zero extra dependencies).
- **Security:** Set `CHAT_PASSWORD` so only friends with the password can join.

---

## 1. Deploy 24/7 on Railway (Easiest Cloud Option — No CLI Needed)

1. Push this repo to GitHub.
2. Go to **[railway.app](https://railway.app/)** → **New Project** → **Deploy from GitHub repo**.
3. Open your new service → **Settings**:
   - **Root Directory:** `Day_7/MiniProject_ChatApp` (Railway auto-detects `Dockerfile`).
4. Go to **Variables** and add:
   - `PORT` = `7000`
   - `CHAT_PASSWORD` = `choose-a-strong-password` *(recommended!)*
5. Go to **Settings → Networking → TCP Proxy**:
   - Click **TCP Proxy** and enter container port **`7000`**.
   - Railway gives you a public address like: `monorail.proxy.rlwy.net:41234`
6. Share **`ChatClient.java`** + that address + your room password with your friends. They run:
   ```powershell
   javac ChatClient.java
   java ChatClient monorail.proxy.rlwy.net:41234
   ```

---

## 2. Deploy 24/7 on Fly.io (Using Included `fly.toml`)

1. Install [flyctl](https://fly.io/docs/flyctl/install/) and log in (`fly auth login`).
2. From `Day_7/MiniProject_ChatApp/`:
   ```powershell
   cd Day_7\MiniProject_ChatApp
   fly apps create your-unique-chat-name
   ```
   Update `app = "your-unique-chat-name"` in `fly.toml`.
3. Set your room password secret and deploy:
   ```powershell
   fly secrets set CHAT_PASSWORD="your-secret-password"
   fly deploy
   ```
4. Allocate a dedicated IPv4 address if prompted (required for raw non-HTTP TCP ports on Fly.io):
   ```powershell
   fly ips allocate-v4
   ```
5. Friends anywhere connect with:
   ```powershell
   javac ChatClient.java
   java ChatClient your-unique-chat-name.fly.dev:7000
   ```

---

## 3. Deploy on Any Cloud VM (AWS EC2 / Oracle Cloud Always Free / DigitalOcean)

1. Create an Ubuntu VM and open **Inbound TCP port `7000`** in its Security Group / Firewall.
2. SSH into the VM and run with Docker:
   ```bash
   docker build -t java-chat .
   docker run -d --name java-chat --restart unless-stopped \
     -p 7000:7000 -e CHAT_PASSWORD="your-secret-password" java-chat
   ```
   *(Or without Docker: install `openjdk-21-jdk`, `javac ChatServer.java`, and run `CHAT_PASSWORD=secret nohup java ChatServer 7000 > chat.log 2>&1 &`.)*
3. Friends connect with:
   ```powershell
   javac ChatClient.java
   java ChatClient <VM-PUBLIC-IP>:7000
   ```

---

## 4. Instant Internet Hosting from Your Own PC (30 Seconds, No Cloud Account)

1. Terminal 1 (start password-protected server on your PC):
   ```powershell
   cd Day_7\MiniProject_ChatApp
   javac ChatServer.java ChatClient.java
   java ChatServer --port 7000 --password mysecret
   ```
2. Terminal 2 (open a public TCP tunnel using built-in Windows `ssh` via Pinggy):
   ```powershell
   ssh -p 443 -R0:localhost:7000 tcp@free.pinggy.io
   ```
   *(Or use **[playit.gg](https://playit.gg/)** for a permanent free TCP address, or `ngrok tcp 7000`.)*
3. Copy the printed `tcp://host:port` and send it to your friends:
   ```powershell
   java ChatClient tcp://your-tunnel-host:12345
   ```
   *(Or run `java ChatClient` and paste the address interactively!)*

---

## 5. Same Wi-Fi / Mobile Hotspot (LAN)

1. Allow TCP port `7000` once (PowerShell as Administrator):
   ```powershell
   New-NetFirewallRule -DisplayName "Java Live Chat Server (TCP 7000)" -Direction Inbound -Protocol TCP -LocalPort 7000 -Action Allow
   ```
2. Run `java ChatServer` — it automatically prints your LAN IP and friend join command.

---

## Chat Commands

### Client Commands
| Command | Action |
|---|---|
| `<message>` | Send a live message to everyone |
| `/users` | List all online users |
| `/pm <user> <message>` | Send a private direct message (alias: `/w`) |
| `/me <action>` | Send an action line (`* Anurag waves`) |
| `/nick <newName>` | Change your username live |
| `/clear` | Clear your terminal screen |
| `/help` | Show available commands |
| `/quit` | Disconnect cleanly (alias: `/exit`) |

### Server Admin Console Commands (When Run Interactively)
| Command | Action |
|---|---|
| `<message>` | Broadcast a `[Host]` announcement |
| `/users` | List connected users and remote IPs |
| `/kick <username>` | Disconnect a user |
| `/stop` | Shut down the server gracefully |
