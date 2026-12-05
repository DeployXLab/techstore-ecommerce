import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { cartService } from '../services/cartService';
import { getEffectivePrice } from '../utils/formatters';
import { useAuth } from './AuthContext';
import { useToast } from './ToastContext';
import type { CartItem, Product } from '../types';

interface CartContextValue {
  items: CartItem[];
  loading: boolean;
  itemCount: number;
  subtotal: number;
  addToCart: (product: Product, quantity?: number) => Promise<boolean>;
  updateQuantity: (productId: number, quantity: number) => Promise<void>;
  removeFromCart: (productId: number) => Promise<void>;
  clearCart: () => Promise<void>;
  refreshCart: () => Promise<void>;
}

const CartContext = createContext<CartContextValue | undefined>(undefined);

export function CartProvider({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, loading: authLoading } = useAuth();
  const { showToast } = useToast();
  const [items, setItems] = useState<CartItem[]>([]);
  const [loading, setLoading] = useState(false);

  const refreshCart = useCallback(async () => {
    if (authLoading) return;
    if (!isAuthenticated) {
      setItems(cartService.getGuestCart());
      return;
    }
    setLoading(true);
    try {
      const serverCart = await cartService.getServerCart();
      setItems(serverCart.items);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to load shopping cart', 'error');
    } finally {
      setLoading(false);
    }
  }, [authLoading, isAuthenticated, showToast]);

  useEffect(() => {
    refreshCart();
  }, [refreshCart]);

  const addToCart = useCallback(
    async (product: Product, quantity = 1): Promise<boolean> => {
      if (product.stockQuantity <= 0) return false;

      if (!isAuthenticated) {
        let updated: CartItem[] = [];
        setItems((prev) => {
          const existing = prev.find((i) => i.product.id === product.id);
          if (existing) {
            const clamped = Math.min(existing.quantity + quantity, product.stockQuantity);
            updated = prev.map((i) => (i.product.id === product.id ? { product, quantity: clamped } : i));
          } else {
            updated = [...prev, { product, quantity: Math.min(quantity, product.stockQuantity) }];
          }
          cartService.saveGuestCart(updated);
          return updated;
        });
        return true;
      }

      try {
        const res = await cartService.addItem(product.id, quantity);
        setItems(res.items);
        return true;
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Could not add product to cart', 'error');
        return false;
      }
    },
    [isAuthenticated, showToast]
  );

  const updateQuantity = useCallback(
    async (productId: number, quantity: number) => {
      if (!isAuthenticated) {
        setItems((prev) => {
          const next =
            quantity <= 0
              ? prev.filter((i) => i.product.id !== productId)
              : prev.map((i) =>
                  i.product.id === productId
                    ? { ...i, quantity: Math.min(quantity, Math.max(1, i.product.stockQuantity)) }
                    : i
                );
          cartService.saveGuestCart(next);
          return next;
        });
        return;
      }

      try {
        const res = await cartService.updateItemQuantity(productId, Math.max(0, quantity));
        setItems(res.items);
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Could not update cart quantity', 'error');
      }
    },
    [isAuthenticated, showToast]
  );

  const removeFromCart = useCallback(
    async (productId: number) => {
      if (!isAuthenticated) {
        setItems((prev) => {
          const next = prev.filter((i) => i.product.id !== productId);
          cartService.saveGuestCart(next);
          return next;
        });
        return;
      }

      try {
        const res = await cartService.removeItem(productId);
        setItems(res.items);
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Could not remove item from cart', 'error');
      }
    },
    [isAuthenticated, showToast]
  );

  const clearCart = useCallback(async () => {
    if (!isAuthenticated) {
      setItems([]);
      cartService.clearGuestCart();
      return;
    }

    try {
      await cartService.clearServerCart();
      setItems([]);
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Could not clear cart', 'error');
    }
  }, [isAuthenticated, showToast]);

  const itemCount = useMemo(() => items.reduce((sum, i) => sum + i.quantity, 0), [items]);
  const subtotal = useMemo(
    () =>
      items.reduce(
        (sum, i) => sum + (i.lineTotal ?? getEffectivePrice(i.product) * i.quantity),
        0
      ),
    [items]
  );

  return (
    <CartContext.Provider
      value={{
        items,
        loading,
        itemCount,
        subtotal,
        addToCart,
        updateQuantity,
        removeFromCart,
        clearCart,
        refreshCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
}

export function useCart(): CartContextValue {
  const ctx = useContext(CartContext);
  if (!ctx) throw new Error('useCart must be used inside CartProvider');
  return ctx;
}
