import React, { useRef, useEffect, useState, useCallback } from 'react';
import { useWebRTCWhiteboard } from '../../hooks/useWebRTCWhiteboard';

interface Point {
    x: number;
    y: number;
}

interface Stroke {
    points: Point[];
    color: string;
    width: number;
    isFinished: boolean; // True if stroke is complete (mouseup)
}

interface WhiteboardProps {
    scopeType: 'ISSUE' | 'BRANCH';
    scopeId: number;
    enabled: boolean;
}

const Whiteboard: React.FC<WhiteboardProps> = ({ scopeType, scopeId, enabled }) => {
    const canvasRef = useRef<HTMLCanvasElement>(null);
    const [isDrawing, setIsDrawing] = useState(false);
    const currentStrokeRef = useRef<Point[]>([]);

    // Store all strokes to redraw if needed (or just draw on top)
    // For a simple implementation, we just draw on the canvas.
    // Ideally, we might want to store history for Undo/Redo, but keeping it simple for now.

    const drawLine = useCallback((start: Point, end: Point, color: string, width: number) => {
        const canvas = canvasRef.current;
        const ctx = canvas?.getContext('2d');
        if (!ctx || !canvas) {
            console.warn('[Whiteboard] No canvas context');
            return;
        }

        console.log('[Whiteboard] Drawing line:', { start, end, color, width, canvasSize: { w: canvas.width, h: canvas.height } });

        ctx.beginPath();
        ctx.moveTo(start.x, start.y);
        ctx.lineTo(end.x, end.y);
        ctx.strokeStyle = color;
        ctx.lineWidth = width;
        ctx.lineCap = 'round';
        ctx.stroke();
    }, []);

    const handleRemoteStroke = useCallback((strokeData: any) => {
        console.log('[Whiteboard] Remote stroke received:', strokeData);
        if (strokeData.type === 'segment') {
            drawLine(strokeData.start, strokeData.end, strokeData.color, strokeData.width);
        }
    }, [drawLine]);

    const { sendStroke } = useWebRTCWhiteboard({
        scopeType,
        scopeId,
        enabled,
        onStrokeReceived: handleRemoteStroke,
    });

    // Handle Canvas Initialization and Resize
    useEffect(() => {
        const initCanvas = () => {
            const canvas = canvasRef.current;
            if (!canvas) return;

            const parent = canvas.parentElement;
            const width = parent?.clientWidth || window.innerWidth;
            const height = parent?.clientHeight || window.innerHeight;

            canvas.width = width;
            canvas.height = height;

            const ctx = canvas.getContext('2d');
            if (ctx) {
                ctx.clearRect(0, 0, width, height);
                // 투명 배경 유지
            }

            console.log('[Whiteboard] Canvas initialized:', { width, height });
        };

        // Initialize after mount
        const timer = setTimeout(initCanvas, 100);
        window.addEventListener('resize', initCanvas);

        return () => {
            clearTimeout(timer);
            window.removeEventListener('resize', initCanvas);
        };
    }, [enabled]);

    const getPoint = (e: React.MouseEvent | React.TouchEvent): Point => {
        if (canvasRef.current) {
            const rect = canvasRef.current.getBoundingClientRect();
            let clientX, clientY;

            if ('touches' in e) {
                clientX = e.touches[0].clientX;
                clientY = e.touches[0].clientY;
            } else {
                clientX = (e as React.MouseEvent).clientX;
                clientY = (e as React.MouseEvent).clientY;
            }

            return {
                x: clientX - rect.left,
                y: clientY - rect.top,
            };
        }
        return { x: 0, y: 0 };
    };

    const startDrawing = (e: React.MouseEvent | React.TouchEvent) => {
        console.log('[Whiteboard] Start drawing');
        setIsDrawing(true);
        const point = getPoint(e);
        currentStrokeRef.current = [point];
    };

    const draw = (e: React.MouseEvent | React.TouchEvent) => {
        if (!isDrawing) return;
        const newPoint = getPoint(e);
        const lastPoint = currentStrokeRef.current[currentStrokeRef.current.length - 1];

        if (lastPoint) {
            // Draw locally
            drawLine(lastPoint, newPoint, '#F8F8FF', 3);

            // Send to peers
            sendStroke({
                type: 'segment',
                start: lastPoint,
                end: newPoint,
                color: '#F8F8FF',
                width: 3,
            });
        }

        currentStrokeRef.current.push(newPoint);
    };

    const stopDrawing = () => {
        console.log('[Whiteboard] Stop drawing');
        setIsDrawing(false);
        currentStrokeRef.current = [];
    };

    if (!enabled) return null;

    return (
        <canvas
            ref={canvasRef}
            className="absolute inset-0 cursor-crosshair touch-none"
            style={{
                backgroundColor: 'transparent',
                zIndex: 50,
            }}
            onMouseDown={startDrawing}
            onMouseMove={draw}
            onMouseUp={stopDrawing}
            onMouseLeave={stopDrawing}
            onTouchStart={startDrawing}
            onTouchMove={draw}
            onTouchEnd={stopDrawing}
        />
    );
};

export default Whiteboard;
