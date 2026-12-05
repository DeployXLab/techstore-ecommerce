import { useEffect, useState, type FormEvent } from 'react';
import { Banknote, Building2, CheckCircle2, CreditCard, MapPin, Store, Truck } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useCart } from '../../context/CartContext';
import { useToast } from '../../context/ToastContext';
import { addressService } from '../../services/addressService';
import { orderService } from '../../services/orderService';
import { formatLKR, getEffectivePrice } from '../../utils/formatters';
import type { PaymentMethod } from '../../types';

export function CheckoutPage() {
  const { user } = useAuth();
  const { items, subtotal, refreshCart } = useCart();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [shippingName, setShippingName] = useState(user?.fullName ?? '');
  const [shippingPhone, setShippingPhone] = useState(user?.phone ?? '');
  const [shippingAddress, setShippingAddress] = useState('');
  const [shippingCity, setShippingCity] = useState('Colombo');
  const [shippingPostalCode, setShippingPostalCode] = useState('00500');
  const [deliveryType, setDeliveryType] = useState<'DELIVERY' | 'PICKUP'>('DELIVERY');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('COD');
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    addressService
      .getMyAddresses()
      .then((list) => {
        const def = list.find((a) => a.defaultAddress) || list[0];
        if (def) {
          setShippingName(def.recipientName);
          setShippingPhone(def.phone);
          setShippingAddress(def.streetAddress);
          setShippingCity(def.city);
          setShippingPostalCode(def.postalCode);
        }
      })
      .catch(() => {});
  }, []);

  if (items.length === 0) {
    return (
      <div className="max-w-2xl mx-auto px-4 py-20 text-center">
        <h1 className="text-2xl font-extrabold text-slate-900">Your cart is empty</h1>
        <p className="text-sm text-slate-500 mt-2">Add products to your cart before proceeding to checkout.</p>
        <Link
          to="/products"
          className="mt-6 inline-block px-6 py-3 rounded-xl bg-blue-600 text-white text-sm font-semibold"
        >
          Browse Products
        </Link>
      </div>
    );
  }

  const shippingFee = deliveryType === 'PICKUP' || subtotal >= 50000 ? 0 : 750;
  const totalAmount = subtotal + shippingFee;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const order = await orderService.createOrder({
        shippingName,
        shippingPhone,
        shippingAddress: deliveryType === 'PICKUP' ? 'TechStore Colombo 05 Flagship Pickup' : shippingAddress,
        shippingCity,
        shippingPostalCode,
        deliveryType,
        paymentMethod,
        notes,
        items: items.map((i) => ({ productId: i.product.id, quantity: i.quantity })),
      });
      await refreshCart();
      showToast(`Order ${order.orderNumber} placed successfully!`);
      navigate('/orders', { state: { newOrderNumber: order.orderNumber } });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to place order');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
      <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 mb-8">Checkout</h1>

      {error && (
        <div className="mb-6 p-4 rounded-2xl bg-rose-50 border border-rose-200 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="grid grid-cols-1 lg:grid-cols-12 gap-8">
        <div className="lg:col-span-7 space-y-6">
          <div className="p-6 rounded-2xl border border-slate-200 bg-white">
            <h2 className="text-base font-bold text-slate-900 mb-4 flex items-center gap-2">
              <Truck className="w-5 h-5 text-blue-600" />
              1. Delivery Option
            </h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => setDeliveryType('DELIVERY')}
                className={`p-4 rounded-xl border-2 text-left transition-all ${
                  deliveryType === 'DELIVERY'
                    ? 'border-blue-600 bg-blue-50/50'
                    : 'border-slate-200 hover:border-slate-300'
                }`}
              >
                <div className="flex items-center gap-2 font-bold text-sm text-slate-900">
                  <Truck className="w-4 h-4 text-blue-600" />
                  Islandwide Courier
                </div>
                <p className="text-xs text-slate-500 mt-1">
                  {subtotal >= 50000 ? 'Free delivery (1–3 business days)' : 'Rs. 750 flat rate'}
                </p>
              </button>

              <button
                type="button"
                onClick={() => setDeliveryType('PICKUP')}
                className={`p-4 rounded-xl border-2 text-left transition-all ${
                  deliveryType === 'PICKUP'
                    ? 'border-blue-600 bg-blue-50/50'
                    : 'border-slate-200 hover:border-slate-300'
                }`}
              >
                <div className="flex items-center gap-2 font-bold text-sm text-slate-900">
                  <Store className="w-4 h-4 text-blue-600" />
                  Store Pickup (Colombo 05)
                </div>
                <p className="text-xs text-slate-500 mt-1">Ready in 2 hours • Free</p>
              </button>
            </div>
          </div>

          <div className="p-6 rounded-2xl border border-slate-200 bg-white space-y-4">
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <MapPin className="w-5 h-5 text-blue-600" />
              2. Contact &amp; Shipping Address
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Recipient Full Name</label>
                <input
                  type="text"
                  required
                  value={shippingName}
                  onChange={(e) => setShippingName(e.target.value)}
                  className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Contact Phone</label>
                <input
                  type="tel"
                  required
                  value={shippingPhone}
                  onChange={(e) => setShippingPhone(e.target.value)}
                  className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
                />
              </div>
            </div>

            {deliveryType === 'DELIVERY' && (
              <>
                <div>
                  <label className="block text-xs font-semibold text-slate-600 mb-1">Street Address</label>
                  <input
                    type="text"
                    required
                    value={shippingAddress}
                    onChange={(e) => setShippingAddress(e.target.value)}
                    placeholder="House No, Street, Area"
                    className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
                  />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-semibold text-slate-600 mb-1">City / District</label>
                    <input
                      type="text"
                      required
                      value={shippingCity}
                      onChange={(e) => setShippingCity(e.target.value)}
                      className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-600 mb-1">Postal Code</label>
                    <input
                      type="text"
                      required
                      value={shippingPostalCode}
                      onChange={(e) => setShippingPostalCode(e.target.value)}
                      className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
                    />
                  </div>
                </div>
              </>
            )}

            <div>
              <label className="block text-xs font-semibold text-slate-600 mb-1">Order Notes (Optional)</label>
              <textarea
                rows={2}
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Delivery instructions or preferred call time..."
                className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
              />
            </div>
          </div>

          <div className="p-6 rounded-2xl border border-slate-200 bg-white">
            <h2 className="text-base font-bold text-slate-900 mb-4 flex items-center gap-2">
              <CreditCard className="w-5 h-5 text-blue-600" />
              3. Payment Method
            </h2>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              {[
                { id: 'COD' as PaymentMethod, label: 'Cash on Delivery', sub: 'Pay upon arrival', icon: Banknote },
                { id: 'CARD' as PaymentMethod, label: 'Visa / Mastercard', sub: 'Instant payment', icon: CreditCard },
                { id: 'BANK_TRANSFER' as PaymentMethod, label: 'Bank Transfer', sub: 'Direct LKR transfer', icon: Building2 },
              ].map((opt) => {
                const Icon = opt.icon;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => setPaymentMethod(opt.id)}
                    className={`p-3.5 rounded-xl border-2 text-left transition-all ${
                      paymentMethod === opt.id
                        ? 'border-blue-600 bg-blue-50/50'
                        : 'border-slate-200 hover:border-slate-300'
                    }`}
                  >
                    <Icon className="w-5 h-5 text-blue-600 mb-2" />
                    <p className="text-sm font-bold text-slate-900">{opt.label}</p>
                    <p className="text-xs text-slate-500">{opt.sub}</p>
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        <div className="lg:col-span-5">
          <div className="sticky top-28 rounded-3xl border border-slate-200 bg-slate-50 p-6 space-y-5">
            <h2 className="text-lg font-extrabold text-slate-900">Order Review</h2>

            <div className="divide-y divide-slate-200 max-h-72 overflow-y-auto pr-1">
              {items.map(({ product, quantity }) => (
                <div key={product.id} className="py-3 flex items-center justify-between gap-3 text-sm">
                  <div className="min-w-0">
                    <p className="font-semibold text-slate-900 truncate">{product.name}</p>
                    <p className="text-xs text-slate-500">Qty: {quantity}</p>
                  </div>
                  <span className="font-bold text-slate-900 shrink-0">
                    {formatLKR(getEffectivePrice(product) * quantity)}
                  </span>
                </div>
              ))}
            </div>

            <div className="pt-4 border-t border-slate-200 space-y-2.5 text-sm">
              <div className="flex justify-between text-slate-600">
                <span>Subtotal</span>
                <span className="font-semibold text-slate-900">{formatLKR(subtotal)}</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Delivery Fee</span>
                <span className="font-semibold text-slate-900">
                  {shippingFee === 0 ? 'FREE' : formatLKR(shippingFee)}
                </span>
              </div>
              <div className="pt-2 border-t border-slate-200 flex justify-between items-baseline">
                <span className="text-base font-bold text-slate-900">Total Payable</span>
                <span className="text-2xl font-extrabold text-blue-700">{formatLKR(totalAmount)}</span>
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full inline-flex items-center justify-center gap-2 py-3.5 px-6 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white font-bold text-sm shadow-sm shadow-blue-600/20 transition-colors"
            >
              <CheckCircle2 className="w-4 h-4" />
              {submitting ? 'Placing Order...' : 'Place Order'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
}
