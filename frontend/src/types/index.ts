export type UserRole = 'CUSTOMER' | 'ADMIN';

export interface User {
  id: number;
  fullName: string;
  email: string;
  phone: string;
  role: UserRole;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface Address {
  id: number;
  label: string;
  recipientName: string;
  phone: string;
  streetAddress: string;
  city: string;
  postalCode: string;
  defaultAddress: boolean;
  createdAt: string;
}

export interface AddressPayload {
  label: string;
  recipientName: string;
  phone: string;
  streetAddress: string;
  city: string;
  postalCode: string;
  defaultAddress: boolean;
}

export type CategorySlug =
  | 'laptops'
  | 'desktop-computers'
  | 'mobile-phones'
  | 'computer-accessories'
  | 'gaming'
  | 'networking'
  | 'storage-devices'
  | string;

export interface Category {
  id: number;
  name: string;
  slug: CategorySlug;
  description: string;
  imageUrl?: string;
  iconName?: string;
  active: boolean;
  productCount: number;
}

export interface Product {
  id: number;
  sku: string;
  name: string;
  slug: string;
  brand: string;
  categoryId: number;
  categorySlug: CategorySlug;
  categoryName: string;
  shortDescription: string;
  description: string;
  price: number;
  discountPrice?: number | null;
  stockQuantity: number;
  lowStockThreshold: number;
  warrantyMonths: number;
  imageUrl: string;
  galleryImages: string[];
  specifications: Record<string, string>;
  trending: boolean;
  newArrival: boolean;
  specialOffer: boolean;
  active: boolean;
  rating: number;
  reviewCount: number;
  createdAt: string;
}

export interface ProductQueryParams {
  search?: string;
  category?: string;
  brand?: string;
  minPrice?: number;
  maxPrice?: number;
  inStockOnly?: boolean;
  specialOfferOnly?: boolean;
  sort?: 'featured' | 'price-asc' | 'price-desc' | 'newest' | 'discount';
}

export interface Banner {
  id: number;
  badge: string;
  title: string;
  subtitle: string;
  ctaText: string;
  ctaLink: string;
  secondaryCtaText?: string;
  secondaryCtaLink?: string;
  imageUrl: string;
  accentGradient: string;
}

export interface BrandItem {
  id: string;
  name: string;
  tagline: string;
}

export interface CartItem {
  id?: number;
  product: Product;
  quantity: number;
  lineTotal?: number;
}

export interface CartResponse {
  id: number;
  items: CartItem[];
  totalItems: number;
  subtotal: number;
  updatedAt: string;
}

export type OrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'PROCESSING'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED';

export type PaymentMethod = 'COD' | 'CARD' | 'BANK_TRANSFER';

export type PaymentStatus = 'PENDING' | 'PAID' | 'REFUNDED';

export interface OrderItem {
  productId: number | null;
  productSlug: string;
  productName: string;
  productSku: string;
  imageUrl: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface Order {
  id: number;
  orderNumber: string;
  userId: number;
  customerName: string;
  customerEmail: string;
  status: OrderStatus;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentStatus;
  deliveryType: 'DELIVERY' | 'PICKUP';
  subtotal: number;
  shippingFee: number;
  totalAmount: number;
  shippingName: string;
  shippingPhone: string;
  shippingAddress: string;
  shippingCity: string;
  shippingPostalCode: string;
  notes?: string;
  items: OrderItem[];
  createdAt: string;
  updatedAt: string;
}

export interface CheckoutPayload {
  shippingName: string;
  shippingPhone: string;
  shippingAddress: string;
  shippingCity: string;
  shippingPostalCode: string;
  deliveryType: 'DELIVERY' | 'PICKUP';
  paymentMethod: PaymentMethod;
  notes?: string;
  items: { productId: number; quantity: number }[];
}

export interface AdminDashboardStats {
  totalRevenue: number;
  totalOrders: number;
  pendingOrders: number;
  totalProducts: number;
  lowStockCount: number;
  outOfStockCount: number;
  recentOrders: Order[];
  lowStockProducts: Product[];
}

export interface ApiErrorPayload {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  validationErrors?: Record<string, string>;
}
