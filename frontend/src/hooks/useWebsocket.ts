import { useState, useEffect, useRef } from 'react';

export interface Order {
    clOrdID: string;
    symbol: string;
    side: string;
    quantity: number;
    price: number;
}

export const useWebSocket = (url: string): Order[] => {
    const [messages, setMessages] = useState<Order[]>([]);
    const wsRef = useRef<WebSocket | null>(null);

    useEffect(() => {
        wsRef.current = new WebSocket(url);

        wsRef.current.onopen = () => {
            console.log('Connected to Order Service');
        };

        wsRef.current.onmessage = (event: MessageEvent) => {
            console.log('Raw data received:', event.data);
            const newOrder: Order = JSON.parse(event.data);
            setMessages(prev => [newOrder, ...prev]);
        };

        wsRef.current.onerror = (error: Event) => {
            console.error('WebSocket error:', error);
        };

        return () => {
            if (wsRef.current) {
                wsRef.current.close();
            }
        };
    }, [url]);

    return messages;
};