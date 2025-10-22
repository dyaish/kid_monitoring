# Kid Monitor Android App

An Android application that allows a parent to listen to audio from a child's device in real-time over the internet.

## Features

- **Parent Mode**: Listen to audio from the child's device
- **Child Mode**: Stream audio to the parent's device
- **Works over Internet**: Devices can be on different networks (WiFi or mobile data)
- **Pairing Code System**: Simple 6-digit code for secure pairing
- Real-time audio streaming using WebSocket relay server
- Foreground service for continuous audio capture
- Automatic permission handling
- Simple and intuitive UI

## Architecture

The app uses a **relay server architecture**:
- **Child Device**: Connects to relay server, captures and streams audio
- **Relay Server**: Cloud-based WebSocket server that forwards audio between devices
- **Parent Device**: Connects to relay server, receives and plays audio

This architecture allows devices to connect from anywhere in the world, not just on the same local network.

## Requirements

### Android App
- Android 7.0 (API 24) or higher
- Internet connection (WiFi or mobile data)
- Microphone permission (for child device)

### Relay Server
- Node.js 14 or higher
- Cloud hosting (Render, Railway, Heroku, etc.)

## Quick Start

### 1. Deploy the Relay Server

Before using the app, you need to deploy the relay server. See detailed instructions in [relay-server/README.md](relay-server/README.md).

**Quick deployment options:**
- **Render.com** (Recommended, Free): Deploy in 2 minutes
- **Railway.app** (Free): Auto-deploy from GitHub
- **Heroku** (Free tier): Deploy via Heroku CLI

Example for Render.com:
1. Go to [render.com](https://render.com) and create account
2. New → Web Service → Connect repository
3. Build: `npm install`, Start: `npm start`
4. Your server URL: `ws://your-app-name.onrender.com`

### 2. Update the App

After deploying the relay server, update the server URL in the app:

Open `app/src/main/java/com/kidmonitor/app/network/NetworkManager.kt` and update line 140:
```kotlin
const val DEFAULT_RELAY_SERVER = "ws://your-server-url.com:3000"
```

Replace `your-server-url.com:3000` with your actual server URL from step 1.

### 3. Build the Android App

1. Open the project in Android Studio
2. Sync Gradle files
3. Build → Build Bundle(s) / APK(s) → Build APK(s)
4. Install the APK on both parent and child devices

## How to Use

### On Child Device

1. Open the app and select **"Child Mode"**
2. Grant all requested permissions when prompted
3. Note the **6-digit pairing code** displayed on screen
4. Press **"Start Service"** to begin streaming
5. Share the pairing code with the parent device (via phone call, text, etc.)
6. Keep the app running in the background

### On Parent Device

1. Open the app and select **"Parent Mode"**
2. Press **"Start Listening"**
3. Enter the **6-digit pairing code** from the child device
4. Press **"Connect"**
5. You will now hear audio from the child's device in real-time

### To Stop

- **Parent**: Press "Stop Listening" to disconnect
- **Child**: Press "Stop Service" to stop streaming

## Permissions

The app requests the following permissions:

### Child Device
- **RECORD_AUDIO**: To capture audio from the microphone
- **INTERNET**: For network communication with relay server
- **FOREGROUND_SERVICE**: To run the audio streaming service in the background
- **WAKE_LOCK**: To prevent the device from sleeping during streaming
- **ACCESS_NETWORK_STATE**: To check network connectivity
- **POST_NOTIFICATIONS**: To show foreground service notification (Android 13+)

### Parent Device
- **INTERNET**: For network communication with relay server
- **ACCESS_NETWORK_STATE**: To check network connectivity

## Project Structure

```
kid_application/
├── app/                          # Android app
│   ├── src/main/
│   │   ├── java/com/kidmonitor/app/
│   │   │   ├── MainActivity.kt           # Mode selection
│   │   │   ├── ParentActivity.kt         # Parent interface
│   │   │   ├── ChildActivity.kt          # Child interface
│   │   │   ├── services/
│   │   │   │   └── AudioStreamService.kt # Audio capture service
│   │   │   └── network/
│   │   │       └── NetworkManager.kt     # WebSocket client
│   │   └── res/                          # UI layouts and resources
│   └── build.gradle
└── relay-server/                 # WebSocket relay server
    ├── server.js                 # Server implementation
    ├── package.json
    └── README.md                 # Deployment instructions
```

## Technical Details

### Audio Configuration
- Sample Rate: 44.1 kHz
- Channel: Mono
- Encoding: PCM 16-bit
- Transport: WebSocket (Base64 encoded JSON)

### Network Protocol
- Protocol: WebSocket (ws:// or wss://)
- Message Format: JSON
- Audio Encoding: Base64 for transport

### Message Types
- `join`: Client joins a room with pairing code
- `audio`: Audio data packet
- `leave`: Client leaves the room
- `joined`: Notification when other party joins
- `left`: Notification when other party leaves
- `error`: Error messages

## Troubleshooting

### Cannot Connect

**Check Relay Server:**
```bash
curl http://your-server-url/health
```
Should return: `{"status":"ok","rooms":0}`

**Common Issues:**
- Ensure relay server is running and accessible
- Verify the server URL in NetworkManager.kt is correct
- Check that both devices have internet connection
- Try regenerating the pairing code on child device

### No Audio

- Check microphone permission on child device
- Ensure volume is turned up on parent device
- Verify the service is running on child device (check notification)
- Check network connection stability on both devices
- Try stopping and restarting the service

### Permissions Denied

- Go to Settings → Apps → Kid Monitor → Permissions
- Manually grant all required permissions
- Restart the app

### Poor Audio Quality / Lag

- Check internet connection speed on both devices
- Deploy relay server closer to users geographically
- Use WiFi instead of mobile data if possible
- Reduce network congestion

## Building for Production

Before releasing to production:

1. **Update Relay Server URL** in NetworkManager.kt with your production server
2. **Use Secure WebSocket (WSS)** instead of WS:
   - Deploy server with HTTPS/SSL
   - Update URL to `wss://` instead of `ws://`
3. **Configure ProGuard** for code obfuscation
4. **Sign the APK** with a release keystore
5. **Test thoroughly** on multiple devices and Android versions
6. **Add analytics** for monitoring usage
7. **Implement proper error handling** and user feedback

## Security Considerations

**Current Implementation**: Basic setup for demonstration and personal use.

**For Production**, consider implementing:

### Server-Side
- **Authentication**: Add user authentication system
- **SSL/TLS**: Use wss:// (secure WebSocket) instead of ws://
- **Rate Limiting**: Prevent abuse and DoS attacks
- **Logging**: Monitor connections and detect suspicious activity
- **Room Expiration**: Auto-close inactive rooms after timeout
- **Password Protection**: Add optional PIN for pairing codes

### App-Side
- **Encrypted Storage**: Encrypt sensitive data
- **Certificate Pinning**: Prevent man-in-the-middle attacks
- **Input Validation**: Validate all user inputs
- **User Consent**: Add clear consent mechanisms
- **Activity Logs**: Log connection history for audit

## Privacy Notice

This app captures and transmits audio from the child device to the parent device. Users should:
- Only use this app with proper consent from all parties
- Be aware that audio is transmitted through a third-party relay server
- Understand local laws regarding audio recording and monitoring
- Use secure WebSocket (WSS) for production environments
- Consider deploying your own private relay server

## Deployment Platforms Comparison

| Platform | Free Tier | Ease | Performance | Custom Domain |
|----------|-----------|------|-------------|---------------|
| Render | ✅ Yes | ⭐⭐⭐⭐⭐ | Good | Yes (paid) |
| Railway | ✅ Yes | ⭐⭐⭐⭐⭐ | Good | Yes |
| Heroku | ⚠️ Limited | ⭐⭐⭐⭐ | Good | Yes |
| DigitalOcean | ❌ No | ⭐⭐⭐ | Excellent | Yes |
| AWS/GCP | ⚠️ Complex | ⭐⭐ | Excellent | Yes |

## Development

### Running Locally

1. **Start Relay Server:**
```bash
cd relay-server
npm install
npm start
```

2. **Update App for Local Testing:**

In NetworkManager.kt, use:
```kotlin
// For Android emulator:
const val DEFAULT_RELAY_SERVER = "ws://10.0.2.2:3000"

// For physical devices on same network:
const val DEFAULT_RELAY_SERVER = "ws://192.168.1.XXX:3000"
```

3. **Build and Run App:**
- Connect devices via ADB or use emulator
- Run from Android Studio

## Contributing

Contributions are welcome! Areas for improvement:
- Add end-to-end encryption
- Implement video streaming
- Add chat functionality
- Create iOS version
- Improve audio quality and compression
- Add network quality indicators

## License

This project is provided as-is for educational and personal use.

## Support

For issues or questions:
1. Check the [Troubleshooting](#troubleshooting) section
2. Review relay server logs for connection issues
3. Verify all permissions are granted
4. Check network connectivity on both devices

## Changelog

### Version 1.0.0
- Initial release
- Real-time audio streaming over internet
- Pairing code system
- Relay server architecture
- Parent and child modes
- Foreground service for reliable streaming
