import { useWebSocketSubscription } from './useWebSocketSubscription';

export interface FriendEvent {
    type: 'FRIEND_ADDED' | 'FRIEND_REMOVED' | 'FRIEND_REQUEST' | 'FRIEND_REQUEST_ACCEPTED';
    userId: number;
    friendId: number;
    friendDisplayName?: string;
    friendEmail?: string;
    friendStatus?: string;
}

/**
 * 친구 관련 실시간 이벤트 수신용 WebSocket 훅
 * @param userId - 현재 사용자 ID
 * @param onFriendEvent - 이벤트 수신 시 콜백
 */
export const useFriendEvents = (
    userId: number | undefined,
    onFriendEvent: (event: FriendEvent) => void
) => {
    useWebSocketSubscription<FriendEvent>({
        topic: `/sub/friends/${userId}`,
        onMessage: onFriendEvent,
        enabled: !!userId,
        debugLabel: 'FriendEvents',
    });
};
