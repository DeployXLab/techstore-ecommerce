import apiClient from './apiClient';
import type {
  AdminDashboardStats,
  Category,
  CategorySlug,
  Order,
  OrderStatus,
  Product,
} from '../types';

export interface ProductFormPayload {
  sku: string;
  name: string;
  brand: string;
  categorySlug: CategorySlug;
  shortDescription: string;
  description: string;
  price: number;
  discountPrice?: number;
  stockQuantity: number;
  lowStockThreshold: number;
  warrantyMonths: number;
  imageUrl: string;
  galleryImages?: string[];
  specifications?: Record<string, string>;
  trending?: boolean;
  newArrival?: boolean;
  specialOffer?: boolean;
  active: boolean;
}

export const adminService = {
  async getDashboardStats(): Promise<AdminDashboardStats> {
    const { data } = await apiClient.get<AdminDashboardStats>('/admin/dashboard');
    return data;
  },

  async getAllProducts(): Promise<Product[]> {
    const { data } = await apiClient.get<Product[]>('/admin/products');
    return data;
  },

  async createProduct(payload: ProductFormPayload): Promise<Product> {
    const { data } = await apiClient.post<Product>('/admin/products', payload);
    return data;
  },

  async updateProduct(id: number, payload: ProductFormPayload): Promise<Product> {
    const { data } = await apiClient.put<Product>(`/admin/products/${id}`, payload);
    return data;
  },

  async deleteProduct(id: number): Promise<void> {
    await apiClient.delete(`/admin/products/${id}`);
  },

  async updateInventory(productId: number, stockQuantity: number): Promise<Product> {
    const { data } = await apiClient.patch<Product>(`/admin/inventory/${productId}`, {
      stockQuantity: Math.max(0, stockQuantity),
    });
    return data;
  },

  async getAllCategories(): Promise<Category[]> {
    const { data } = await apiClient.get<Category[]>('/admin/categories');
    return data;
  },

  async getAllOrders(): Promise<Order[]> {
    const { data } = await apiClient.get<Order[]>('/admin/orders');
    return data;
  },

  async updateOrderStatus(orderNumber: string, status: OrderStatus): Promise<Order> {
    const { data } = await apiClient.patch<Order>(`/admin/orders/${encodeURIComponent(orderNumber)}/status`, {
      status,
    });
    return data;
  },
};
