import { useEffect, useRef, useState, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useAuth } from '../contexts/AuthContext';

// WebRTC Configuration using Google's public STUN servers
const WEBRTC_CONFIG: RTCConfiguration = {
    iceServers: [
        { urls: 'stun:stun.l.google.com:19302' },
        { urls: 'stun:stun1.l.google.com:19302' },
    ],
};

type SignalingType = 'OFFER' | 'ANSWER' | 'ICE_CANDIDATE' | 'JOIN' | 'LEAVE';

interface SignalingMessage {
    type: SignalingType;
    senderId: number;
    targetId?: number | null;
    payload?: string | null;
}

interface WebRTCWhiteboardProps {
    scopeType: 'ISSUE' | 'BRANCH';
    scopeId: number;
    enabled: boolean;
    onStrokeReceived: (stroke: any) => void;
}

export const useWebRTCWhiteboard = ({
    scopeType,
    scopeId,
    enabled,
    onStrokeReceived,
}: WebRTCWhiteboardProps) => {
    const { user } = useAuth();
    const clientRef = useRef<Client | null>(null);
    const peersRef = useRef<Map<number, RTCPeerConnection>>(new Map());
    const dataChannelsRef = useRef<Map<number, RTCDataChannel>>(new Map());
    const [isConnected, setIsConnected] = useState(false);

    // Refs for latest values (to avoid stale closures)
    const scopeTypeRef = useRef(scopeType);
    const scopeIdRef = useRef(scopeId);
    const userRef = useRef(user);
    const onStrokeReceivedRef = useRef(onStrokeReceived);

    // Update refs when values change
    useEffect(() => {
        scopeTypeRef.current = scopeType;
        scopeIdRef.current = scopeId;
        userRef.current = user;
        onStrokeReceivedRef.current = onStrokeReceived;
    }, [scopeType, scopeId, user, onStrokeReceived]);

    // Setup Data Channel
    const setupDataChannel = useCallback((dc: RTCDataChannel, targetId: number) => {
        dc.onopen = () => {
            console.log(`[WebRTC] Data Channel OPEN with peer ${targetId}`);
            dataChannelsRef.current.set(targetId, dc);
        };
        dc.onmessage = (event) => {
            console.log(`[WebRTC] Data received from peer ${targetId}:`, event.data);
            const data = JSON.parse(event.data);
            onStrokeReceivedRef.current(data);
        };
        dc.onclose = () => {
            console.log(`[WebRTC] Data Channel CLOSED with peer ${targetId}`);
            dataChannelsRef.current.delete(targetId);
        };
        dc.onerror = (error) => {
            console.error(`[WebRTC] Data Channel ERROR with peer ${targetId}:`, error);
        };
    }, []);

    // Create Peer Connection
    const createPeerConnection = useCallback(async (targetId: number, isInitiator: boolean) => {
        const currentUser = userRef.current;
        const currentScopeType = scopeTypeRef.current;
        const currentScopeId = scopeIdRef.current;

        if (!currentUser) {
            console.warn('[WebRTC] No user, cannot create peer connection');
            return;
        }

        if (peersRef.current.has(targetId)) {
            console.log(`[WebRTC] PeerConnection already exists with ${targetId}`);
            return;
        }

        console.log(`[WebRTC] Creating PeerConnection with ${targetId} (Initiator: ${isInitiator})`);
        const pc = new RTCPeerConnection(WEBRTC_CONFIG);

        // Connection state monitoring
        pc.onconnectionstatechange = () => {
            console.log(`[WebRTC] Connection state with ${targetId}: ${pc.connectionState}`);
        };

        pc.oniceconnectionstatechange = () => {
            console.log(`[WebRTC] ICE connection state with ${targetId}: ${pc.iceConnectionState}`);
        };

        // ICE Candidate handling
        pc.onicecandidate = (event) => {
            if (event.candidate && clientRef.current?.active) {
                console.log(`[WebRTC] Sending ICE candidate to ${targetId}`);
                clientRef.current.publish({
                    destination: `/pub/whiteboard/${currentScopeType.toLowerCase()}/${currentScopeId}/signal`,
                    body: JSON.stringify({
                        type: 'ICE_CANDIDATE',
                        senderId: currentUser.id,
                        targetId: targetId,
                        payload: JSON.stringify(event.candidate),
                    } as SignalingMessage),
                });
            }
        };

        peersRef.current.set(targetId, pc);

        if (isInitiator) {
            // Create Data Channel first (before offer)
            console.log(`[WebRTC] Creating Data Channel for peer ${targetId}`);
            const dc = pc.createDataChannel('whiteboard');
            setupDataChannel(dc, targetId);

            // Create and send Offer
            try {
                const offer = await pc.createOffer();
                await pc.setLocalDescription(offer);
                console.log(`[WebRTC] Sending OFFER to ${targetId}`);

                clientRef.current?.publish({
                    destination: `/pub/whiteboard/${currentScopeType.toLowerCase()}/${currentScopeId}/signal`,
                    body: JSON.stringify({
                        type: 'OFFER',
                        senderId: currentUser.id,
                        targetId: targetId,
                        payload: JSON.stringify(offer),
                    } as SignalingMessage),
                });
            } catch (error) {
                console.error(`[WebRTC] Error creating offer:`, error);
            }
        } else {
            // Listen for incoming Data Channel
            pc.ondatachannel = (event) => {
                console.log(`[WebRTC] Received Data Channel from peer ${targetId}`);
                setupDataChannel(event.channel, targetId);
            };
        }
    }, [setupDataChannel]);

    // Handle Offer
    const handleOffer = useCallback(async (signal: SignalingMessage) => {
        const currentUser = userRef.current;
        const currentScopeType = scopeTypeRef.current;
        const currentScopeId = scopeIdRef.current;

        if (!currentUser) return;

        const targetId = signal.senderId;
        console.log(`[WebRTC] Received OFFER from ${targetId}`);

        await createPeerConnection(targetId, false);
        const pc = peersRef.current.get(targetId);
        if (!pc) {
            console.error(`[WebRTC] No peer connection for ${targetId}`);
            return;
        }

        try {
            const offerDesc = new RTCSessionDescription(JSON.parse(signal.payload!));
            await pc.setRemoteDescription(offerDesc);

            const answer = await pc.createAnswer();
            await pc.setLocalDescription(answer);

            console.log(`[WebRTC] Sending ANSWER to ${targetId}`);
            clientRef.current?.publish({
                destination: `/pub/whiteboard/${currentScopeType.toLowerCase()}/${currentScopeId}/signal`,
                body: JSON.stringify({
                    type: 'ANSWER',
                    senderId: currentUser.id,
                    targetId: targetId,
                    payload: JSON.stringify(answer),
                } as SignalingMessage),
            });
        } catch (error) {
            console.error(`[WebRTC] Error handling offer:`, error);
        }
    }, [createPeerConnection]);

    // Handle Answer
    const handleAnswer = useCallback(async (signal: SignalingMessage) => {
        console.log(`[WebRTC] Received ANSWER from ${signal.senderId}`);
        const pc = peersRef.current.get(signal.senderId);
        if (pc) {
            try {
                const answerDesc = new RTCSessionDescription(JSON.parse(signal.payload!));
                await pc.setRemoteDescription(answerDesc);
                console.log(`[WebRTC] Remote description set for ${signal.senderId}`);
            } catch (error) {
                console.error(`[WebRTC] Error handling answer:`, error);
            }
        } else {
            console.warn(`[WebRTC] No peer connection for answer from ${signal.senderId}`);
        }
    }, []);

    // Handle ICE Candidate
    const handleIceCandidate = useCallback(async (signal: SignalingMessage) => {
        console.log(`[WebRTC] Received ICE candidate from ${signal.senderId}`);
        const pc = peersRef.current.get(signal.senderId);
        if (pc) {
            try {
                const candidate = new RTCIceCandidate(JSON.parse(signal.payload!));
                await pc.addIceCandidate(candidate);
            } catch (error) {
                console.error(`[WebRTC] Error adding ICE candidate:`, error);
            }
        } else {
            console.warn(`[WebRTC] No peer connection for ICE candidate from ${signal.senderId}`);
        }
    }, []);

    // Close Peer Connection
    const closePeerConnection = useCallback((targetId: number) => {
        console.log(`[WebRTC] Closing connection with ${targetId}`);
        const pc = peersRef.current.get(targetId);
        if (pc) {
            pc.close();
            peersRef.current.delete(targetId);
        }
        const dc = dataChannelsRef.current.get(targetId);
        if (dc) {
            dc.close();
            dataChannelsRef.current.delete(targetId);
        }
    }, []);

    // Handle Signaling Message
    const handleSignalingMessage = useCallback(async (signal: SignalingMessage) => {
        console.log(`[WebRTC] Signaling message received:`, signal.type, 'from', signal.senderId);

        switch (signal.type) {
            case 'JOIN':
                // New user joined, create offer to them
                await createPeerConnection(signal.senderId, true);
                break;
            case 'LEAVE':
                closePeerConnection(signal.senderId);
                break;
            case 'OFFER':
                await handleOffer(signal);
                break;
            case 'ANSWER':
                await handleAnswer(signal);
                break;
            case 'ICE_CANDIDATE':
                await handleIceCandidate(signal);
                break;
        }
    }, [createPeerConnection, closePeerConnection, handleOffer, handleAnswer, handleIceCandidate]);

    // Cleanup WebRTC
    const cleanupWebRTC = useCallback(() => {
        console.log('[WebRTC] Cleaning up all connections');
        peersRef.current.forEach((pc, _id) => {
            pc.close();
        });
        peersRef.current.clear();
        dataChannelsRef.current.forEach((dc) => {
            dc.close();
        });
        dataChannelsRef.current.clear();
    }, []);

    // Main WebSocket Effect
    useEffect(() => {
        if (!enabled || !user) {
            console.log('[WebRTC] Not enabled or no user');
            return;
        }

        console.log(`[WebRTC] Connecting to whiteboard: ${scopeType}/${scopeId}`);

        const client = new Client({
            webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
            connectHeaders: { Authorization: `Bearer ${localStorage.getItem('accessToken')}` },
            debug: (str) => {
                console.log('[STOMP]', str);
            },
            onConnect: () => {
                console.log('[WebRTC] WebSocket connected');
                setIsConnected(true);

                // Subscribe to broadcast channel
                const broadcastDest = `/sub/whiteboard/${scopeType.toLowerCase()}/${scopeId}`;
                console.log(`[WebRTC] Subscribing to: ${broadcastDest}`);
                client.subscribe(broadcastDest, (message) => {
                    const signal: SignalingMessage = JSON.parse(message.body);
                    console.log(`[WebRTC] Broadcast message:`, signal.type, 'from', signal.senderId);
                    if (signal.senderId !== user.id) {
                        handleSignalingMessage(signal);
                    }
                });

                // Subscribe to private channel
                const privateDest = `/sub/whiteboard/${scopeType.toLowerCase()}/${scopeId}/user/${user.id}`;
                console.log(`[WebRTC] Subscribing to: ${privateDest}`);
                client.subscribe(privateDest, (message) => {
                    const signal: SignalingMessage = JSON.parse(message.body);
                    console.log(`[WebRTC] Private message:`, signal.type, 'from', signal.senderId);
                    handleSignalingMessage(signal);
                });

                // Send JOIN signal
                const joinDest = `/pub/whiteboard/${scopeType.toLowerCase()}/${scopeId}/signal`;
                console.log(`[WebRTC] Sending JOIN to: ${joinDest}`);
                client.publish({
                    destination: joinDest,
                    body: JSON.stringify({
                        type: 'JOIN',
                        senderId: user.id,
                        payload: null,
                    } as SignalingMessage),
                });
            },
            onStompError: (frame) => {
                console.error('[STOMP] Error:', frame.headers['message']);
                console.error('[STOMP] Details:', frame.body);
            },
            onDisconnect: () => {
                console.log('[WebRTC] WebSocket disconnected');
                setIsConnected(false);
            },
        });

        client.activate();
        clientRef.current = client;

        return () => {
            console.log('[WebRTC] Cleanup - deactivating client');
            if (client.active) {
                // Send LEAVE signal before disconnecting
                try {
                    client.publish({
                        destination: `/pub/whiteboard/${scopeType.toLowerCase()}/${scopeId}/signal`,
                        body: JSON.stringify({
                            type: 'LEAVE',
                            senderId: user.id,
                            payload: null,
                        } as SignalingMessage),
                    });
                } catch (e) {
                    // Ignore errors during cleanup
                }
                client.deactivate();
            }
            cleanupWebRTC();
            setIsConnected(false);
        };
    }, [enabled, user, scopeType, scopeId, handleSignalingMessage, cleanupWebRTC]);

    // Send Stroke to all peers
    const sendStroke = useCallback((stroke: any) => {
        const data = JSON.stringify(stroke);
        const channelCount = dataChannelsRef.current.size;
        console.log(`[WebRTC] Sending stroke to ${channelCount} peers`);

        dataChannelsRef.current.forEach((dc, peerId) => {
            if (dc.readyState === 'open') {
                dc.send(data);
                console.log(`[WebRTC] Sent to peer ${peerId}`);
            } else {
                console.log(`[WebRTC] Channel to peer ${peerId} not open: ${dc.readyState}`);
            }
        });
    }, []);

    return { isConnected, sendStroke };
};
