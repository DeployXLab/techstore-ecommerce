import apiClient from './apiClient';
import type { CheckoutPayload, Order } from '../types';

export const orderService = {
  async createOrder(payload: CheckoutPayload): Promise<Order> {
    const { data } = await apiClient.post<Order>('/orders', payload);
    return data;
  },

  async getMyOrders(): Promise<Order[]> {
    const { data } = await apiClient.get<Order[]>('/orders');
    return data;
  },

  async getOrderByNumber(orderNumber: string): Promise<Order> {
    const { data } = await apiClient.get<Order>(`/orders/${encodeURIComponent(orderNumber)}`);
    return data;
  },

  async cancelOrder(orderNumber: string): Promise<Order> {
    const { data } = await apiClient.patch<Order>(`/orders/${encodeURIComponent(orderNumber)}/cancel`);
    return data;
  },
};
