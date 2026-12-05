import apiClient from './apiClient';
import { FEATURED_BRANDS, HERO_BANNERS } from '../config/storefrontConfig';
import type { Banner, BrandItem, Category, Product, ProductQueryParams } from '../types';

export const productService = {
  async getCategories(): Promise<Category[]> {
    const { data } = await apiClient.get<Category[]>('/categories');
    return data;
  },

  getBanners(): Banner[] {
    return HERO_BANNERS;
  },

  async getBrands(): Promise<string[]> {
    const { data } = await apiClient.get<string[]>('/products/brands');
    return data;
  },

  getFeaturedBrands(): BrandItem[] {
    return FEATURED_BRANDS;
  },

  async getProducts(params: ProductQueryParams = {}): Promise<Product[]> {
    const query: Record<string, string | number | boolean> = {};
    if (params.search?.trim()) query.q = params.search.trim();
    if (params.category && params.category !== 'all') query.category = params.category;
    if (params.brand && params.brand !== 'all') query.brand = params.brand;
    if (typeof params.minPrice === 'number' && !Number.isNaN(params.minPrice)) query.minPrice = params.minPrice;
    if (typeof params.maxPrice === 'number' && !Number.isNaN(params.maxPrice)) query.maxPrice = params.maxPrice;
    if (params.inStockOnly) query.inStockOnly = true;
    if (params.specialOfferOnly) query.specialOfferOnly = true;
    if (params.sort) query.sort = params.sort;

    const { data } = await apiClient.get<Product[]>('/products', { params: query });
    return data;
  },

  async getProductById(id: number): Promise<Product> {
    const { data } = await apiClient.get<Product>(`/products/${id}`);
    return data;
  },

  async getProductBySlug(slug: string): Promise<Product> {
    const { data } = await apiClient.get<Product>(`/products/slug/${encodeURIComponent(slug)}`);
    return data;
  },

  async getRelatedProducts(product: Product, limit = 4): Promise<Product[]> {
    const all = await this.getProducts({ category: product.categorySlug });
    return all.filter((p) => p.id !== product.id).slice(0, limit);
  },
};
