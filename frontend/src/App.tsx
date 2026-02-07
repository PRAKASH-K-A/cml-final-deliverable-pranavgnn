import { useWebSocket, type Order } from './hooks/useWebsocket'
import { cn } from '@/utils'

function App() {
  const orders = useWebSocket('ws://localhost:8080')

  return (
    <div className="min-h-screen bg-[#f3fecb] p-8">
      <div className="max-w-6xl mx-auto">
        <h1 className="text-3xl font-bold text-[#333] mb-6">Live Order Blotter</h1>
        
        <div className="bg-[#444]/40 rounded-lg shadow-xl overflow-hidden">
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
                <tr key={order.clOrdID || index} className="text-[#444] text-sm">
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
      </div>
    </div>
  )
}

export default App
