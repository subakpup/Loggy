import { useEffect, useRef } from 'react';
import { useDmWebSocketContext } from '../contexts/DmWebSocketContext';
import type { DmMessageDto } from '../api/dm';

/**
 * DM 실시간 메시지 수신/발신을 위한 WebSocket 훅
 * - Context를 통해 공유된 WebSocket 연결 사용
 * @param userId - 현재 사용자 ID (호환성을 위해 유지, 실제로는 Context에서 처리)
 * @param onMessage - 새 DM 메시지 수신 시 콜백
 */
export const useDmWebSocket = (
    userId: number | undefined,
    onMessage: (message: DmMessageDto) => void
) => {
    const { sendMessage, addMessageListener } = useDmWebSocketContext();
    const onMessageRef = useRef(onMessage);

    // Keep callback ref updated
    useEffect(() => {
        onMessageRef.current = onMessage;
    }, [onMessage]);

    // Register message listener
    useEffect(() => {
        if (!userId) return;

        const unsubscribe = addMessageListener((msg) => {
            onMessageRef.current(msg);
        });

        return unsubscribe;
    }, [userId, addMessageListener]);

    /**
     * DM 메시지 전송
     */
    const sendDmMessage = (sessionId: number, content: string) => {
        sendMessage(sessionId, content);
    };

    return { sendDmMessage };
};
