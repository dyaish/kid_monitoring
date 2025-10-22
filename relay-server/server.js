const WebSocket = require('ws');
const http = require('http');

const PORT = process.env.PORT || 3000;

// Create HTTP server
const server = http.createServer((req, res) => {
    if (req.url === '/health') {
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ status: 'ok', rooms: rooms.size }));
    } else {
        res.writeHead(200, { 'Content-Type': 'text/plain' });
        res.end('Kid Monitor Relay Server is running');
    }
});

// Create WebSocket server
const wss = new WebSocket.Server({ server });

// Store rooms with their connections
// rooms = { roomCode: { parent: WebSocket, child: WebSocket } }
const rooms = new Map();

wss.on('connection', (ws) => {
    console.log('New connection established');

    let currentRoom = null;
    let role = null;

    ws.on('message', (message) => {
        try {
            const data = JSON.parse(message);

            switch (data.type) {
                case 'join':
                    handleJoin(ws, data);
                    currentRoom = data.room;
                    role = data.role;
                    break;

                case 'audio':
                    handleAudio(ws, data);
                    break;

                case 'leave':
                    handleLeave(ws, data);
                    break;

                default:
                    console.log('Unknown message type:', data.type);
            }
        } catch (error) {
            console.error('Error parsing message:', error);
            ws.send(JSON.stringify({
                type: 'error',
                message: 'Invalid message format'
            }));
        }
    });

    ws.on('close', () => {
        console.log('Connection closed');
        if (currentRoom && role) {
            cleanupConnection(currentRoom, role);
        }
    });

    ws.on('error', (error) => {
        console.error('WebSocket error:', error);
    });
});

function handleJoin(ws, data) {
    const { room, role } = data;

    if (!room || !role) {
        ws.send(JSON.stringify({
            type: 'error',
            message: 'Room and role are required'
        }));
        return;
    }

    // Create room if it doesn't exist
    if (!rooms.has(room)) {
        rooms.set(room, {});
    }

    const roomData = rooms.get(room);

    // Check if role is already taken
    if (roomData[role]) {
        ws.send(JSON.stringify({
            type: 'error',
            message: `${role} already connected to this room`
        }));
        return;
    }

    // Add connection to room
    roomData[role] = ws;
    console.log(`${role} joined room ${room}`);

    // Notify the other party if they're already connected
    const otherRole = role === 'parent' ? 'child' : 'parent';
    if (roomData[otherRole]) {
        roomData[otherRole].send(JSON.stringify({
            type: 'joined',
            role: role
        }));

        ws.send(JSON.stringify({
            type: 'joined',
            role: otherRole
        }));
    }

    ws.send(JSON.stringify({
        type: 'success',
        message: 'Successfully joined room'
    }));
}

function handleAudio(ws, data) {
    const { room, data: audioData } = data;

    if (!room || !audioData) {
        return;
    }

    const roomData = rooms.get(room);
    if (!roomData) {
        return;
    }

    // Find sender role
    let senderRole = null;
    if (roomData.parent === ws) {
        senderRole = 'parent';
    } else if (roomData.child === ws) {
        senderRole = 'child';
    }

    if (!senderRole) {
        return;
    }

    // Forward audio to the other party
    const receiverRole = senderRole === 'parent' ? 'child' : 'parent';
    const receiver = roomData[receiverRole];

    if (receiver && receiver.readyState === WebSocket.OPEN) {
        receiver.send(JSON.stringify({
            type: 'audio',
            data: audioData
        }));
    }
}

function handleLeave(ws, data) {
    const { room } = data;

    if (!room) {
        return;
    }

    const roomData = rooms.get(room);
    if (!roomData) {
        return;
    }

    // Find and remove the connection
    let role = null;
    if (roomData.parent === ws) {
        role = 'parent';
        delete roomData.parent;
    } else if (roomData.child === ws) {
        role = 'child';
        delete roomData.child;
    }

    if (role) {
        console.log(`${role} left room ${room}`);

        // Notify the other party
        const otherRole = role === 'parent' ? 'child' : 'parent';
        if (roomData[otherRole]) {
            roomData[otherRole].send(JSON.stringify({
                type: 'left',
                role: role
            }));
        }

        // Clean up empty rooms
        if (!roomData.parent && !roomData.child) {
            rooms.delete(room);
            console.log(`Room ${room} deleted (empty)`);
        }
    }
}

function cleanupConnection(room, role) {
    const roomData = rooms.get(room);
    if (!roomData) {
        return;
    }

    delete roomData[role];
    console.log(`${role} disconnected from room ${room}`);

    // Notify the other party
    const otherRole = role === 'parent' ? 'child' : 'parent';
    if (roomData[otherRole]) {
        roomData[otherRole].send(JSON.stringify({
            type: 'left',
            role: role
        }));
    }

    // Clean up empty rooms
    if (!roomData.parent && !roomData.child) {
        rooms.delete(room);
        console.log(`Room ${room} deleted (empty)`);
    }
}

// Start server
server.listen(PORT, () => {
    console.log(`Kid Monitor Relay Server is running on port ${PORT}`);
    console.log(`WebSocket endpoint: ws://localhost:${PORT}`);
});

// Graceful shutdown
process.on('SIGTERM', () => {
    console.log('SIGTERM signal received: closing HTTP server');
    server.close(() => {
        console.log('HTTP server closed');
    });
});
