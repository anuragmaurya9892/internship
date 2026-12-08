# Live Multi-Client Terminal Chat App (Two-PC Guide)

Chat live in the terminal with your friend on another PC using pure Java TCP sockets (`java.net.ServerSocket` + `java.net.Socket`).

- **Host PC (You):** Runs `ChatServer.java` (and `ChatClient.java` in a second terminal to chat).
- **Friend's PC:** Only needs **one file**: `ChatClient.java` (any Java 11+ JDK installed, zero extra libraries).

---

## Option A: Same Wi-Fi or Mobile Hotspot (LAN — Fastest)

### Step 1 — Allow Port `7000` on Windows Firewall (Host PC Only, One-Time)
Open **PowerShell as Administrator** on the host PC and run:

```powershell
New-NetFirewallRule -DisplayName "Java Live Chat Server (TCP 7000)" -Direction Inbound -Protocol TCP -LocalPort 7000 -Action Allow
```

*(To remove the rule later: `Remove-NetFirewallRule -DisplayName "Java Live Chat Server (TCP 7000)"`)*

### Step 2 — Start the Server (Host PC)
```powershell
cd Day_7\MiniProject_ChatApp
javac ChatServer.java ChatClient.java
java ChatServer
```

The server automatically detects your Wi-Fi / LAN IP and prints the exact command to send to your friend, for example:
```text
Listening on : 0.0.0.0:7000 (all network interfaces)
LAN IP       : 192.168.137.63
Tell your friend (same Wi-Fi/Hotspot) to run:
  java ChatClient 192.168.137.63 7000
```

### Step 3 — Join the Chat on Your PC (Host PC, 2nd Terminal)
```powershell
cd Day_7\MiniProject_ChatApp
java ChatClient localhost 7000
```

### Step 4 — Friend Joins from Their PC
Send **`ChatClient.java`** to your friend (WhatsApp, email, GitHub, USB). On their PC, they run:

```powershell
javac ChatClient.java
java ChatClient 192.168.137.63 7000
```
*(Or simply run `java ChatClient` and type the IP and port interactively when prompted.)*

---

## Option B: Different Networks / Across Cities (Over the Internet)

Home routers block direct incoming connections from the public Internet. Use either of these free tools (no router settings needed):

### Method 1 — Tailscale (Recommended, Private Mesh LAN)
1. Both you and your friend install [Tailscale](https://tailscale.com/) (or share a machine in Tailscale).
2. Start `java ChatServer` on your PC.
3. Find your Tailscale IP (`100.x.x.x`) via `tailscale ip -4`.
4. Your friend runs:
   ```powershell
   java ChatClient 100.x.x.x 7000
   ```

### Method 2 — TCP Tunnel with `ngrok` (Friend Needs Nothing Extra!)
1. On the host PC, start the server:
   ```powershell
   java ChatServer 7000
   ```
2. In another terminal on the host PC, open a TCP tunnel:
   ```powershell
   ngrok tcp 7000
   ```
3. `ngrok` prints a forwarding address like `tcp://0.tcp.in.ngrok.io:14829`.
4. Your friend simply runs:
   ```powershell
   java ChatClient 0.tcp.in.ngrok.io 14829
   ```

---

## Chat Commands

### Client Commands
| Command | Action |
|---|---|
| `<message>` | Send a live message to everyone in the room |
| `/users` | List all online users |
| `/pm <user> <message>` | Send a private direct message (alias: `/w`) |
| `/me <action>` | Send an action line (e.g., `/me waves` → `* Anurag waves`) |
| `/nick <newName>` | Change your username live |
| `/clear` | Clear your terminal screen |
| `/help` | Show available commands |
| `/quit` | Disconnect cleanly (alias: `/exit`) |

### Server Admin Console Commands (Host Terminal)
| Command | Action |
|---|---|
| `<message>` | Broadcast a `[Host]` announcement to all connected users |
| `/users` | List connected users and their IP addresses |
| `/kick <username>` | Disconnect a user |
| `/stop` | Shut down the server gracefully and notify everyone |
