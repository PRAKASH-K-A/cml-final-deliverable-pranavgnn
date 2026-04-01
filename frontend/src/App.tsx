import { useWebSocket, type Order, type Trade } from './hooks/useWebsocket'
import { cn } from '@/utils'

function App() {
  const { orders, trades } = useWebSocket('ws://localhost:8080')

  return (
    <div className="min-h-screen bg-[#f3fecb] p-8">
      <div className="max-w-6xl mx-auto">
        <h1 className="text-3xl font-bold text-[#333] mb-6">Live Order Blotter</h1>

        <div className="bg-[#444]/40 rounded-lg shadow-xl overflow-hidden mb-8">
          <table className="w-full">
            <thead className="bg-[#444]/50 text-md text-left">
              <tr className="text-[#ddd]">
                <th className="px-6 py-3">ID</th>
                <th className="px-6 py-3">SYMBOL</th>
                <th className="px-6 py-3">SIDE</th>
                <th className="px-6 py-3">QUANTITY</th>
                <th className="px-6 py-3">PRICE</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#444]/20">
              {orders.map((order: Order, index: number) => (
                <tr key={order.orderId || order.clOrdID || index} className="text-[#444] text-sm">
                  <td className="px-6 py-4">{order.clOrdID}</td>
                  <td className="px-6 py-4">{order.symbol}</td>
                  <td className="px-6 py-4 font-semibold">
                    <span className={cn("font-semibold", order.side === '1' ? 'text-[#189034]' : 'text-[#c9381e]')}>
                      {order.side === '1' ? 'BUY' : 'SELL'}
                    </span>
                  </td>
                  <td className="px-6 py-4">{order.quantity}</td>
                  <td className="px-6 py-4">${order.price}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <h2 className="text-2xl font-bold text-[#333] mb-4">Trade Confirmations</h2>
        <div className="bg-[#444]/40 rounded-lg shadow-xl overflow-hidden">
          <table className="w-full">
            <thead className="bg-[#444]/50 text-md text-left">
              <tr className="text-[#ddd]">
                <th className="px-6 py-3">EXEC ID</th>
                <th className="px-6 py-3">ORDER ID</th>
                <th className="px-6 py-3">SYMBOL</th>
                <th className="px-6 py-3">SIDE</th>
                <th className="px-6 py-3">QTY</th>
                <th className="px-6 py-3">PRICE</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#444]/20">
              {trades.map((trade: Trade) => (
                <tr key={trade.execId} className="text-[#444] text-sm">
                  <td className="px-6 py-4">{trade.execId}</td>
                  <td className="px-6 py-4">{trade.orderId}</td>
                  <td className="px-6 py-4">{trade.symbol}</td>
                  <td className="px-6 py-4 font-semibold">
                    <span className={cn("font-semibold", trade.side === '1' ? 'text-[#189034]' : 'text-[#c9381e]')}>
                      {trade.side === '1' ? 'BUY' : 'SELL'}
                    </span>
                  </td>
                  <td className="px-6 py-4">{trade.execQty}</td>
                  <td className="px-6 py-4">${trade.execPrice}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}

export default App
