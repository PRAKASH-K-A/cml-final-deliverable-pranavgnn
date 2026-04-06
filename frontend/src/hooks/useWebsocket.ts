import { useState, useEffect, useRef } from 'react';

export interface Order {
    orderId: string;
    clOrdID: string;
    symbol: string;
    side: string;
    quantity: number;
    price: number;
}

export interface Trade {
    execId: string;
    orderId: string;
    symbol: string;
    side: string;
    execQty: number;
    execPrice: number;
    matchTime: string;
}

export interface OptionUpdate {
    optionSymbol: string;
    spotPrice: number;
    price: number;
    timestamp: string;
}

interface SocketPayload {
    type: 'ORDER' | 'TRADE' | 'OPTION_UPDATE';
    data: Order | Trade | OptionUpdate;
}

interface WebsocketState {
    orders: Order[];
    trades: Trade[];
    optionQuotes: OptionUpdate[];
}

export const useWebSocket = (url: string): WebsocketState => {
    const [orders, setOrders] = useState<Order[]>([]);
    const [trades, setTrades] = useState<Trade[]>([]);
    const [optionQuotes, setOptionQuotes] = useState<OptionUpdate[]>([]);
    const wsRef = useRef<WebSocket | null>(null);

    useEffect(() => {
        wsRef.current = new WebSocket(url);

        wsRef.current.onopen = () => {
            console.log('Connected to Order Service');
        };

        wsRef.current.onmessage = (event: MessageEvent) => {
            console.log('Raw data received:', event.data);
            const payload: SocketPayload = JSON.parse(event.data);

            if (payload.type === 'ORDER') {
                const newOrder = payload.data as Order;
                setOrders(prev => [newOrder, ...prev]);
            }

            if (payload.type === 'TRADE') {
                const newTrade = payload.data as Trade;
                setTrades(prev => [newTrade, ...prev]);
            }

            if (payload.type === 'OPTION_UPDATE') {
                const quote = payload.data as OptionUpdate;
                setOptionQuotes(prev => [quote, ...prev].slice(0, 50));
            }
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

    return { orders, trades, optionQuotes };
};