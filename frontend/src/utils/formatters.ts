import type { Product } from '../types';

export function formatLKR(amount: number): string {
  return `Rs. ${Math.round(amount).toLocaleString('en-LK')}`;
}

export function getEffectivePrice(product: Pick<Product, 'price' | 'discountPrice'>): number {
  if (product.discountPrice && product.discountPrice > 0 && product.discountPrice < product.price) {
    return product.discountPrice;
  }
  return product.price;
}

export function getDiscountPercent(product: Pick<Product, 'price' | 'discountPrice'>): number {
  if (!product.discountPrice || product.discountPrice >= product.price) {
    return 0;
  }
  return Math.round(((product.price - product.discountPrice) / product.price) * 100);
}

export function formatDate(dateStr: string): string {
  return new Date(dateStr).toLocaleDateString('en-LK', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

export function formatDateTime(dateStr: string): string {
  return new Date(dateStr).toLocaleString('en-LK', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export const FALLBACK_PRODUCT_IMAGE =
  "data:image/svg+xml;utf8,%3Csvg xmlns='http://www.w3.org/2000/svg' width='600' height='600' viewBox='0 0 600 600'%3E%3Crect width='600' height='600' fill='%23f1f5f9'/%3E%3Crect x='190' y='190' width='220' height='150' rx='16' fill='%23dbeafe' stroke='%232563eb' stroke-width='6'/%3E%3Crect x='255' y='360' width='90' height='16' rx='8' fill='%2394a3b8'/%3E%3Ctext x='300' y='430' font-family='sans-serif' font-size='22' font-weight='600' fill='%23475569' text-anchor='middle'%3ETechStore Hardware%3C/text%3E%3C/svg%3E";

export function handleImageError(e: React.SyntheticEvent<HTMLImageElement>): void {
  const target = e.currentTarget;
  if (target.dataset.fallbackApplied) return;
  target.dataset.fallbackApplied = 'true';
  target.src = FALLBACK_PRODUCT_IMAGE;
}
