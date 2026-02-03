import { useState, useRef, useCallback } from 'react';

export interface UseInfiniteScrollOptions<T> {
    fetchMore: (beforeSeq: number | null) => Promise<T[]>;
    pageSize?: number;
    getSeq: (item: T) => number;
}

export interface UseInfiniteScrollResult<T> {
    items: T[];
    setItems: React.Dispatch<React.SetStateAction<T[]>>;
    hasMore: boolean;
    isLoading: boolean;
    oldestSeq: number | null;
    handleScroll: (e: React.UIEvent<HTMLElement>) => void;
    containerRef: React.RefObject<HTMLDivElement | null>;
    reset: () => void;
}

/**
 * 무한 스크롤 로직을 위한 공통 훅
 * 채팅, DM 등에서 이전 메시지 로드에 사용
 */
export const useInfiniteScroll = <T>({
    fetchMore,
    pageSize = 50,
    getSeq,
}: UseInfiniteScrollOptions<T>): UseInfiniteScrollResult<T> => {
    const [items, setItems] = useState<T[]>([]);
    const [hasMore, setHasMore] = useState(true);
    const [isLoading, setIsLoading] = useState(false);
    const [oldestSeq, setOldestSeq] = useState<number | null>(null);
    const containerRef = useRef<HTMLDivElement | null>(null);

    const handleScroll = useCallback(async (e: React.UIEvent<HTMLElement>) => {
        const target = e.currentTarget;
        if (isLoading || !hasMore || target.scrollTop !== 0) return;

        setIsLoading(true);
        const prevScrollHeight = target.scrollHeight;

        try {
            const olderItems = await fetchMore(oldestSeq);

            if (olderItems.length > 0) {
                setItems(prev => [...olderItems, ...prev]);
                setOldestSeq(getSeq(olderItems[0]));
                setHasMore(olderItems.length >= pageSize);

                requestAnimationFrame(() => {
                    if (containerRef.current) {
                        containerRef.current.scrollTop =
                            containerRef.current.scrollHeight - prevScrollHeight;
                    }
                });
            } else {
                setHasMore(false);
            }
        } catch (error) {
            console.error('Failed to load more items:', error);
        } finally {
            setIsLoading(false);
        }
    }, [fetchMore, hasMore, isLoading, oldestSeq, pageSize, getSeq]);

    const reset = useCallback(() => {
        setItems([]);
        setHasMore(true);
        setOldestSeq(null);
    }, []);

    return {
        items,
        setItems,
        hasMore,
        isLoading,
        oldestSeq,
        handleScroll,
        containerRef,
        reset,
    };
};
