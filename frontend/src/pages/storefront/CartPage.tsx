import { ArrowRight, Minus, Plus, ShoppingCart, Trash2, Truck } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useCart } from '../../context/CartContext';
import { useToast } from '../../context/ToastContext';
import { formatLKR, getEffectivePrice, handleImageError } from '../../utils/formatters';

export function CartPage() {
  const { items, loading, itemCount, subtotal, updateQuantity, removeFromCart, clearCart } = useCart();
  const { showToast } = useToast();

  const shippingFee = subtotal === 0 || subtotal >= 50000 ? 0 : 750;
  const total = subtotal + shippingFee;

  if (loading) {
    return (
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-4">
        <div className="h-10 w-56 rounded-xl bg-slate-100 animate-pulse" />
        <div className="h-44 rounded-2xl bg-slate-100 animate-pulse" />
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
      <div className="flex flex-wrap items-center justify-between gap-4 pb-6 mb-8 border-b border-slate-200">
        <div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900">Shopping Cart</h1>
          <p className="text-sm text-slate-500 mt-1">
            {itemCount} {itemCount === 1 ? 'item' : 'items'} in your cart
          </p>
        </div>
        {items.length > 0 && (
          <button
            type="button"
            onClick={async () => {
              await clearCart();
              showToast('Shopping cart cleared', 'info');
            }}
            className="text-sm font-semibold text-rose-600 hover:text-rose-700"
          >
            Clear Cart
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <div className="text-center py-20 px-4 rounded-3xl border border-dashed border-slate-300 bg-slate-50">
          <ShoppingCart className="w-14 h-14 text-slate-300 mx-auto mb-4" />
          <h2 className="text-xl font-bold text-slate-900">Your TechStore cart is empty</h2>
          <p className="text-sm text-slate-500 mt-1.5">
            Discover laptops, smartphones, gaming gear, and accessories at great LKR prices.
          </p>
          <Link
            to="/products"
            className="mt-6 inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
          >
            Start Shopping
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8">
          <div className="lg:col-span-8 space-y-4">
            {items.map(({ product, quantity }) => {
              const unitPrice = getEffectivePrice(product);
              return (
                <div
                  key={product.id}
                  className="flex flex-col sm:flex-row sm:items-center gap-4 p-4 sm:p-5 rounded-2xl border border-slate-200 bg-white"
                >
                  <Link
                    to={`/products/${product.slug}`}
                    className="w-full sm:w-28 h-28 rounded-xl overflow-hidden bg-slate-50 shrink-0"
                  >
                    <img
                      src={product.imageUrl}
                      alt={product.name}
                      onError={handleImageError}
                      className="w-full h-full object-cover"
                    />
                  </Link>

                  <div className="flex-1 min-w-0">
                    <span className="text-[11px] font-bold uppercase tracking-wider text-blue-600">
                      {product.brand}
                    </span>
                    <Link
                      to={`/products/${product.slug}`}
                      className="block text-base font-bold text-slate-900 hover:text-blue-600 truncate mt-0.5"
                    >
                      {product.name}
                    </Link>
                    <p className="text-xs text-slate-500 mt-0.5">
                      Unit Price: {formatLKR(unitPrice)} • {product.stockQuantity} in stock
                    </p>

                    <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                      <div className="flex items-center border border-slate-300 rounded-xl">
                        <button
                          type="button"
                          onClick={() => updateQuantity(product.id, quantity - 1)}
                          className="p-2 text-slate-600 hover:text-slate-900"
                          aria-label="Decrease quantity"
                        >
                          <Minus className="w-3.5 h-3.5" />
                        </button>
                        <span className="w-9 text-center text-sm font-bold">{quantity}</span>
                        <button
                          type="button"
                          disabled={quantity >= product.stockQuantity}
                          onClick={() => updateQuantity(product.id, quantity + 1)}
                          className="p-2 text-slate-600 hover:text-slate-900 disabled:opacity-40"
                          aria-label="Increase quantity"
                        >
                          <Plus className="w-3.5 h-3.5" />
                        </button>
                      </div>

                      <div className="flex items-center gap-4">
                        <span className="text-base font-extrabold text-slate-900">
                          {formatLKR(unitPrice * quantity)}
                        </span>
                        <button
                          type="button"
                          onClick={async () => {
                            await removeFromCart(product.id);
                            showToast('Item removed from cart', 'info');
                          }}
                          className="p-2 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50 transition-colors"
                          aria-label="Remove item"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>

          <div className="lg:col-span-4">
            <div className="sticky top-28 rounded-3xl border border-slate-200 bg-slate-50 p-6 space-y-5">
              <h2 className="text-lg font-extrabold text-slate-900">Order Summary</h2>

              <div className="space-y-3 text-sm">
                <div className="flex justify-between text-slate-600">
                  <span>Subtotal ({itemCount} items)</span>
                  <span className="font-semibold text-slate-900">{formatLKR(subtotal)}</span>
                </div>
                <div className="flex justify-between text-slate-600">
                  <span>Islandwide Delivery</span>
                  <span className="font-semibold text-slate-900">
                    {shippingFee === 0 ? (
                      <span className="text-emerald-600">FREE</span>
                    ) : (
                      formatLKR(shippingFee)
                    )}
                  </span>
                </div>
              </div>

              {subtotal < 50000 && (
                <div className="p-3 rounded-xl bg-blue-50 border border-blue-100 text-xs text-blue-800 flex items-center gap-2">
                  <Truck className="w-4 h-4 text-blue-600 shrink-0" />
                  Add {formatLKR(50000 - subtotal)} more for free delivery!
                </div>
              )}

              <div className="pt-4 border-t border-slate-200 flex justify-between items-baseline">
                <span className="text-base font-bold text-slate-900">Total</span>
                <span className="text-2xl font-extrabold text-blue-700">{formatLKR(total)}</span>
              </div>

              <Link
                to="/checkout"
                className="w-full inline-flex items-center justify-center gap-2 py-3.5 px-6 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-bold text-sm shadow-sm shadow-blue-600/20 transition-colors"
              >
                Proceed to Checkout
                <ArrowRight className="w-4 h-4" />
              </Link>

              <Link
                to="/products"
                className="block text-center text-xs font-semibold text-slate-600 hover:text-blue-600"
              >
                Continue Shopping
              </Link>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
