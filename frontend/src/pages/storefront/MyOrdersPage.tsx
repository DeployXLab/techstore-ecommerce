import { useEffect, useState } from 'react';
import { AlertCircle, Eye, Package, ShoppingBag, X, XCircle } from 'lucide-react';
import { Link, useLocation } from 'react-router-dom';
import { useToast } from '../../context/ToastContext';
import { orderService } from '../../services/orderService';
import { formatDateTime, formatLKR, handleImageError } from '../../utils/formatters';
import type { Order, OrderStatus } from '../../types';

const STATUS_BADGE: Record<OrderStatus, string> = {
  PENDING: 'bg-amber-50 text-amber-700 border-amber-200',
  CONFIRMED: 'bg-blue-50 text-blue-700 border-blue-200',
  PROCESSING: 'bg-indigo-50 text-indigo-700 border-indigo-200',
  SHIPPED: 'bg-cyan-50 text-cyan-700 border-cyan-200',
  DELIVERED: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  CANCELLED: 'bg-rose-50 text-rose-700 border-rose-200',
};

export function MyOrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const { showToast } = useToast();
  const location = useLocation();
  const newOrderNumber = (location.state as { newOrderNumber?: string } | null)?.newOrderNumber;

  const loadOrders = () => {
    setLoading(true);
    setError('');
    orderService
      .getMyOrders()
      .then(setOrders)
      .catch((err) => setError(err instanceof Error ? err.message : 'Unable to load orders'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadOrders();
  }, []);

  const handleInspectOrder = async (orderNumber: string) => {
    try {
      const detail = await orderService.getOrderByNumber(orderNumber);
      setSelectedOrder(detail);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to load order details', 'error');
    }
  };

  const handleCancel = async (orderNumber: string) => {
    try {
      await orderService.cancelOrder(orderNumber);
      showToast(`Order ${orderNumber} cancelled and stock restored.`, 'info');
      loadOrders();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to cancel order', 'error');
    }
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
      <div className="flex items-center justify-between gap-4 pb-6 mb-8 border-b border-slate-200">
        <div className="flex items-center gap-3">
          <div className="w-11 h-11 rounded-2xl bg-blue-50 text-blue-600 flex items-center justify-center">
            <Package className="w-5 h-5" />
          </div>
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900">My Orders</h1>
            <p className="text-sm text-slate-500">Track status, items, and payment details</p>
          </div>
        </div>
        <Link to="/products" className="text-sm font-semibold text-blue-600 hover:text-blue-700">
          Shop More →
        </Link>
      </div>

      {newOrderNumber && (
        <div className="mb-6 p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-sm text-emerald-800">
          Thank you! Your order <strong>{newOrderNumber}</strong> has been received and is now pending confirmation.
        </div>
      )}

      {error && (
        <div className="mb-6 flex items-center gap-3 p-4 rounded-2xl bg-rose-50 border border-rose-200 text-sm text-rose-700">
          <AlertCircle className="w-5 h-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div className="space-y-4">
          {[1, 2].map((n) => (
            <div key={n} className="h-44 rounded-2xl bg-slate-100 animate-pulse" />
          ))}
        </div>
      ) : orders.length === 0 ? (
        <div className="text-center py-16 rounded-3xl border border-dashed border-slate-300 bg-slate-50">
          <ShoppingBag className="w-12 h-12 text-slate-300 mx-auto mb-3" />
          <h2 className="text-lg font-bold text-slate-900">No orders placed yet</h2>
          <p className="text-sm text-slate-500 mt-1">Once you complete checkout, your orders will appear here.</p>
          <Link
            to="/products"
            className="mt-6 inline-block px-6 py-3 rounded-xl bg-blue-600 text-white text-sm font-semibold"
          >
            Browse Products
          </Link>
        </div>
      ) : (
        <div className="space-y-5">
          {orders.map((order) => (
            <div key={order.id} className="rounded-2xl border border-slate-200 bg-white overflow-hidden">
              <div className="p-4 sm:p-5 bg-slate-50 border-b border-slate-200 flex flex-wrap items-center justify-between gap-4">
                <div className="flex flex-wrap items-center gap-x-6 gap-y-2 text-sm">
                  <div>
                    <span className="text-xs text-slate-500 block">Order Number</span>
                    <span className="font-bold text-slate-900 font-mono">{order.orderNumber}</span>
                  </div>
                  <div>
                    <span className="text-xs text-slate-500 block">Placed On</span>
                    <span className="font-medium text-slate-800">{formatDateTime(order.createdAt)}</span>
                  </div>
                  <div>
                    <span className="text-xs text-slate-500 block">Payment</span>
                    <span className="font-medium text-slate-800">
                      {order.paymentMethod.replace('_', ' ')} ({order.paymentStatus})
                    </span>
                  </div>
                </div>

                <div className="flex items-center gap-2.5">
                  <span
                    className={`px-3 py-1 rounded-full text-xs font-bold border ${STATUS_BADGE[order.status]}`}
                  >
                    {order.status}
                  </span>
                  <button
                    type="button"
                    onClick={() => handleInspectOrder(order.orderNumber)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl border border-slate-200 bg-white text-xs font-semibold text-slate-700 hover:bg-slate-100"
                  >
                    <Eye className="w-3.5 h-3.5" />
                    Details
                  </button>
                  {order.status === 'PENDING' && (
                    <button
                      type="button"
                      onClick={() => handleCancel(order.orderNumber)}
                      className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl border border-rose-200 text-xs font-semibold text-rose-600 hover:bg-rose-50"
                    >
                      <XCircle className="w-3.5 h-3.5" />
                      Cancel
                    </button>
                  )}
                </div>
              </div>

              <div className="p-4 sm:p-5 divide-y divide-slate-100">
                {order.items.map((item, idx) => (
                  <div key={`${order.id}-${idx}`} className="py-3 first:pt-0 last:pb-0 flex items-center gap-4">
                    <img
                      src={item.imageUrl}
                      alt={item.productName}
                      onError={handleImageError}
                      className="w-16 h-16 rounded-xl object-cover bg-slate-50 border border-slate-200 shrink-0"
                    />
                    <div className="flex-1 min-w-0">
                      <Link
                        to={`/products/${item.productSlug}`}
                        className="text-sm font-bold text-slate-900 hover:text-blue-600 truncate block"
                      >
                        {item.productName}
                      </Link>
                      <p className="text-xs text-slate-500 mt-0.5">
                        {formatLKR(item.unitPrice)} × {item.quantity}
                      </p>
                    </div>
                    <span className="text-sm font-bold text-slate-900">{formatLKR(item.lineTotal)}</span>
                  </div>
                ))}
              </div>

              <div className="px-4 sm:px-5 py-3.5 bg-slate-50/70 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2 text-sm">
                <span className="text-slate-500 text-xs">
                  Delivering to: <strong className="text-slate-700">{order.shippingAddress}, {order.shippingCity}</strong>
                </span>
                <span className="font-extrabold text-slate-900 text-base">
                  Total: <span className="text-blue-700">{formatLKR(order.totalAmount)}</span>
                </span>
              </div>
            </div>
          ))}
        </div>
      )}

      {selectedOrder && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50">
          <div className="bg-white rounded-3xl max-w-xl w-full max-h-[90vh] overflow-y-auto p-6 shadow-2xl">
            <div className="flex items-center justify-between pb-4 mb-4 border-b border-slate-200">
              <div>
                <h3 className="text-lg font-extrabold text-slate-900 font-mono">{selectedOrder.orderNumber}</h3>
                <p className="text-xs text-slate-500">{formatDateTime(selectedOrder.createdAt)}</p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedOrder(null)}
                className="p-1.5 rounded-lg text-slate-400 hover:bg-slate-100"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="space-y-4 text-sm">
              <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 space-y-1">
                <p className="font-bold text-slate-900">{selectedOrder.shippingName}</p>
                <p className="text-slate-600">{selectedOrder.shippingPhone}</p>
                <p className="text-slate-600">
                  {selectedOrder.shippingAddress}, {selectedOrder.shippingCity} ({selectedOrder.shippingPostalCode})
                </p>
                <p className="text-xs text-blue-700 font-semibold pt-1">
                  {selectedOrder.deliveryType} • {selectedOrder.paymentMethod} ({selectedOrder.paymentStatus})
                </p>
              </div>
              <div className="divide-y divide-slate-100">
                {selectedOrder.items.map((item, idx) => (
                  <div key={idx} className="py-2.5 flex justify-between gap-4">
                    <div>
                      <p className="font-semibold text-slate-900">{item.productName}</p>
                      <p className="text-xs text-slate-500">
                        {formatLKR(item.unitPrice)} × {item.quantity}
                      </p>
                    </div>
                    <span className="font-bold text-slate-900">{formatLKR(item.lineTotal)}</span>
                  </div>
                ))}
              </div>
              <div className="pt-3 border-t border-slate-200 space-y-1 text-sm">
                <div className="flex justify-between text-slate-600">
                  <span>Subtotal</span>
                  <span>{formatLKR(selectedOrder.subtotal)}</span>
                </div>
                <div className="flex justify-between text-slate-600">
                  <span>Shipping</span>
                  <span>{selectedOrder.shippingFee === 0 ? 'FREE' : formatLKR(selectedOrder.shippingFee)}</span>
                </div>
                <div className="flex justify-between font-extrabold text-base pt-1">
                  <span>Total</span>
                  <span className="text-blue-700">{formatLKR(selectedOrder.totalAmount)}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
