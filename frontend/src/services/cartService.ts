import apiClient from './apiClient';
import type { CartItem, CartResponse } from '../types';

const GUEST_CART_KEY = 'techstore_guest_cart_v1';

export const cartService = {
  getGuestCart(): CartItem[] {
    try {
      const raw = localStorage.getItem(GUEST_CART_KEY);
      if (!raw) return [];
      return JSON.parse(raw) as CartItem[];
    } catch {
      return [];
    }
  },

  saveGuestCart(items: CartItem[]): void {
    localStorage.setItem(GUEST_CART_KEY, JSON.stringify(items));
  },

  clearGuestCart(): void {
    localStorage.removeItem(GUEST_CART_KEY);
  },

  async getServerCart(): Promise<CartResponse> {
    const { data } = await apiClient.get<CartResponse>('/cart');
    return data;
  },

  async addItem(productId: number, quantity: number): Promise<CartResponse> {
    const { data } = await apiClient.post<CartResponse>('/cart/items', { productId, quantity });
    return data;
  },

  async updateItemQuantity(productId: number, quantity: number): Promise<CartResponse> {
    const { data } = await apiClient.put<CartResponse>(`/cart/items/${productId}`, { quantity });
    return data;
  },

  async removeItem(productId: number): Promise<CartResponse> {
    const { data } = await apiClient.delete<CartResponse>(`/cart/items/${productId}`);
    return data;
  },

  async clearServerCart(): Promise<void> {
    await apiClient.delete('/cart');
  },

  async mergeGuestCartToServer(): Promise<CartResponse | null> {
    const guestItems = this.getGuestCart();
    if (guestItems.length === 0) return null;
    let latest: CartResponse | null = null;
    for (const item of guestItems) {
      try {
        latest = await this.addItem(item.product.id, item.quantity);
      } catch {
        // Ignore items that are out of stock or exceed remaining stock during merge
      }
    }
    this.clearGuestCart();
    return latest;
  },
};
