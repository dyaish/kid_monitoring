# Kid Monitor Relay Server

This is the WebSocket relay server that enables the Kid Monitor Android app to work over the internet (not just local WiFi).

## What It Does

The relay server acts as a middleman between the parent and child devices:
1. Child device connects to the server with a pairing code
2. Parent device connects to the server with the same pairing code
3. Server forwards audio data between the two devices

## Requirements

- Node.js 14 or higher
- npm or yarn

## Local Development

1. Install dependencies:
```bash
npm install
```

2. Start the server:
```bash
npm start
```

3. The server will run on port 3000 by default
4. WebSocket endpoint: `ws://localhost:3000`

For development with auto-restart:
```bash
npm run dev
```

## Environment Variables

- `PORT` - Server port (default: 3000)

## Deployment

### Option 1: Deploy to Render.com (Free)

1. Create account at [render.com](https://render.com)
2. Click "New +" and select "Web Service"
3. Connect your GitHub repository
4. Configure:
   - Name: `kid-monitor-relay`
   - Environment: `Node`
   - Build Command: `npm install`
   - Start Command: `npm start`
   - Instance Type: Free
5. Click "Create Web Service"
6. Your WebSocket URL will be: `ws://your-app-name.onrender.com`

### Option 2: Deploy to Railway.app (Free)

1. Create account at [railway.app](https://railway.app)
2. Click "New Project" → "Deploy from GitHub repo"
3. Select your repository
4. Railway will auto-detect Node.js and deploy
5. Your WebSocket URL will be: `ws://your-app.railway.app`

### Option 3: Deploy to Heroku

1. Install Heroku CLI
2. Login: `heroku login`
3. Create app: `heroku create kid-monitor-relay`
4. Deploy:
```bash
git push heroku main
```
5. Your WebSocket URL will be: `ws://kid-monitor-relay.herokuapp.com`

### Option 4: Deploy to DigitalOcean/AWS/GCP

1. Create a virtual machine (Ubuntu recommended)
2. Install Node.js:
```bash
curl -fsSL https://deb.nodesource.com/setup_18.x | sudo -E bash -
sudo apt-get install -y nodejs
```
3. Clone your repository
4. Install dependencies: `npm install`
5. Install PM2 for process management:
```bash
sudo npm install -g pm2
pm2 start server.js --name kid-monitor-relay
pm2 save
pm2 startup
```
6. Configure firewall to allow port 3000 (or your chosen port)
7. Your WebSocket URL will be: `ws://your-server-ip:3000`

### Using a Domain Name

If you have a domain name:
1. Point your domain to your server's IP
2. Set up nginx as a reverse proxy
3. Use SSL/TLS certificate (Let's Encrypt)
4. Your WebSocket URL will be: `wss://your-domain.com` (secure)

Example nginx configuration:
```nginx
server {
    listen 80;
    server_name your-domain.com;

    location / {
        proxy_pass http://localhost:3000;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
    }
}
```

## Updating the Android App

After deploying the server, update the relay server URL in the Android app:

1. Open `NetworkManager.kt`
2. Update the `DEFAULT_RELAY_SERVER` constant:
```kotlin
const val DEFAULT_RELAY_SERVER = "ws://your-server-url.com:3000"
```
3. Rebuild the Android app

## Monitoring

Check server health:
```bash
curl http://your-server-url/health
```

Response:
```json
{
  "status": "ok",
  "rooms": 0
}
```

## Security Considerations

For production use, consider:
- Use WSS (WebSocket Secure) instead of WS
- Add authentication/authorization
- Implement rate limiting
- Add connection timeout mechanisms
- Monitor for abuse
- Add logging and analytics

## Troubleshooting

### Connection Issues
- Ensure firewall allows WebSocket connections
- Check that the server is running: `curl http://your-server-url/health`
- Verify the URL format: `ws://` not `http://`

### High Latency
- Deploy the server closer to users geographically
- Check server resource usage
- Consider using a CDN or edge computing platform

## License

MIT
