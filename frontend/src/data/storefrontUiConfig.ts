import type { Banner, BrandItem } from '../types';

export const HERO_BANNERS: Banner[] = [
  {
    id: 1,
    badge: 'NEW ARRIVAL • ISLANDWIDE DELIVERY',
    title: 'Next-Gen Computing Power, Delivered to Your Door',
    subtitle:
      'Discover genuine Apple, ASUS, Dell & Lenovo laptops with official Sri Lankan warranty and 0% installment options.',
    ctaText: 'Shop Laptops',
    ctaLink: '/categories/laptops',
    secondaryCtaText: 'View All Deals',
    secondaryCtaLink: '/products?offer=true',
    imageUrl: 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=1000&q=85',
    accentGradient: 'from-blue-600 to-indigo-700',
  },
  {
    id: 2,
    badge: 'SPECIAL OFFER • SAVE UP TO 20%',
    title: 'Level Up Your Gaming & Creator Setup',
    subtitle:
      'RTX-powered gaming laptops, ultra-fast NVMe storage, and low-latency peripherals engineered for peak frames.',
    ctaText: 'Explore Gaming',
    ctaLink: '/categories/gaming',
    secondaryCtaText: 'Browse Accessories',
    secondaryCtaLink: '/categories/computer-accessories',
    imageUrl: 'https://images.unsplash.com/photo-1612287230202-1ff1d85d1bdf?auto=format&fit=crop&w=1000&q=85',
    accentGradient: 'from-slate-900 to-blue-900',
  },
  {
    id: 3,
    badge: 'TRCSL APPROVED • GENUINE STOCK',
    title: 'Flagship 5G Smartphones & Smart Connectivity',
    subtitle:
      'Upgrade to the latest iPhone, Galaxy S-series, and Wi-Fi 6E mesh routers backed by TechStore Care.',
    ctaText: 'Shop Mobile Phones',
    ctaLink: '/categories/mobile-phones',
    secondaryCtaText: 'Networking Gear',
    secondaryCtaLink: '/categories/networking',
    imageUrl: 'https://images.unsplash.com/photo-1592899677977-9c10ca588bbd?auto=format&fit=crop&w=1000&q=85',
    accentGradient: 'from-blue-700 to-cyan-700',
  },
];

export const FEATURED_BRANDS: BrandItem[] = [
  { id: 'apple', name: 'Apple', tagline: 'Authorized Ecosystem' },
  { id: 'asus', name: 'ASUS', tagline: 'ROG & Zenbook' },
  { id: 'samsung', name: 'Samsung', tagline: 'Galaxy & NVMe' },
  { id: 'dell', name: 'Dell', tagline: 'XPS & OptiPlex' },
  { id: 'logitech', name: 'Logitech', tagline: 'Pro Peripherals' },
  { id: 'tp-link', name: 'TP-Link', tagline: 'Archer & Deco' },
  { id: 'kingston', name: 'Kingston', tagline: 'Fury & SSDs' },
  { id: 'lenovo', name: 'Lenovo', tagline: 'ThinkPad & Legion' },
];
