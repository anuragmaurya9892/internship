# Day 7 — Computer Networks & Java Network Programming (`java.net`)

Complete lab programs, practical exercises, and multi-client TCP chat mini-project based on the Day 7 notes and lab guide.

## Folder Structure

```text
Day_7/
├── JavaNetworking/          # Core Lab Guide Programs (Labs 1–6 & Exercises 1–4, 6)
│   ├── InetAddressDemo.java
│   ├── URLDemo.java
│   ├── URLConnectionDemo.java
│   ├── TCPServer.java
│   ├── TCPClient.java
│   ├── UDPServer.java
│   ├── UDPClient.java
│   ├── NetworkDemo.java
│   ├── NetworkInterfaceAndURIDemo.java
│   ├── TwoWayTCPServer.java
│   └── TwoWayTCPClient.java
├── PracticalExercises/      # Additional Section 10 Exercises (Exercises 5, 7, 8)
│   ├── TCPSumServer.java
│   ├── TCPSumClient.java
│   ├── UDPSquareServer.java
│   ├── UDPSquareClient.java
│   ├── StudentInfoServer.java
│   └── StudentInfoClient.java
└── MiniProject_ChatApp/     # Recommended Mini-Project (Multi-Client TCP Chat)
    ├── ChatServer.java
    └── ChatClient.java
```

---

## Port Map

| Program | Protocol | Port |
|---|---|---|
| `TCPServer` / `TCPClient` | TCP | `5000` |
| `TCPSumServer` / `TCPSumClient` | TCP | `5001` |
| `StudentInfoServer` / `StudentInfoClient` | TCP | `5002` |
| `TwoWayTCPServer` / `TwoWayTCPClient` | TCP | `5003` |
| `UDPServer` / `UDPClient` | UDP | `6000` |
| `UDPSquareServer` / `UDPSquareClient` | UDP | `6001` |
| `ChatServer` / `ChatClient` | TCP | `7000` |

---

## 1. Core `JavaNetworking` Programs

```powershell
cd Day_7\JavaNetworking

# 1. InetAddress (default: www.google.com, or pass any hostname)
javac InetAddressDemo.java
java InetAddressDemo

# 2. URL Parsing (default: https://www.google.com/search?q=java)
javac URLDemo.java
java URLDemo

# 3. URLConnection (requires internet; default: https://example.com)
javac URLConnectionDemo.java
java URLConnectionDemo

# 4. NetworkDemo
javac NetworkDemo.java
java NetworkDemo
```

### TCP Client–Server (Two Terminals)

```powershell
# Terminal 1 (start server first)
cd Day_7\JavaNetworking
javac TCPServer.java
java TCPServer

# Terminal 2
cd Day_7\JavaNetworking
javac TCPClient.java
java TCPClient
```

### UDP Client–Server (Two Terminals)

```powershell
# Terminal 1 (start server first)
cd Day_7\JavaNetworking
javac UDPServer.java
java UDPServer

# Terminal 2
cd Day_7\JavaNetworking
javac UDPClient.java
java UDPClient
```

---

## 2. Section 10 Practical Exercises

```powershell
cd Day_7\PracticalExercises

# Exercise 5: TCP Sum of Two Numbers
# Terminal 1:
javac TCPSumServer.java; java TCPSumServer
# Terminal 2:
javac TCPSumClient.java; java TCPSumClient 15 27

# Exercise 7: UDP Square of a Number
# Terminal 1:
javac UDPSquareServer.java; java UDPSquareServer
# Terminal 2:
javac UDPSquareClient.java; java UDPSquareClient 12

# Exercise 8: Client-Server Student Information System
# Terminal 1:
javac StudentInfoServer.java; java StudentInfoServer
# Terminal 2:
javac StudentInfoClient.java; java StudentInfoClient
```

---

## 3. Mini Project — Multi-Client TCP Chat Application

Open **3 or more terminals** (1 server + 2+ clients):

```powershell
# Terminal 1 (Server)
cd Day_7\MiniProject_ChatApp
javac ChatServer.java ChatClient.java
java ChatServer

# Terminal 2 (Client 1)
cd Day_7\MiniProject_ChatApp
java ChatClient

# Terminal 3 (Client 2)
cd Day_7\MiniProject_ChatApp
java ChatClient
```

### Supported Chat Commands
- `/users` — List currently connected users
- `/pm <username> <message>` — Send a private message
- `/help` — Show available commands
- `/quit` — Leave the chat cleanly
