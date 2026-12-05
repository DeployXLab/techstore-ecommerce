import { useEffect, useState, type FormEvent } from 'react';
import {
  AlertCircle,
  ArrowRight,
  ChevronLeft,
  ChevronRight,
  CreditCard,
  Gamepad2,
  HardDrive,
  Headphones,
  Keyboard,
  Laptop,
  Mail,
  Monitor,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Tag,
  TrendingUp,
  Truck,
  Wifi,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { ProductCard } from '../../components/product/ProductCard';
import { useToast } from '../../context/ToastContext';
import { productService } from '../../services/productService';
import { getDiscountPercent, handleImageError } from '../../utils/formatters';
import type { Banner, BrandItem, Category, Product } from '../../types';

const CATEGORY_ICON_MAP: Record<string, React.ComponentType<{ className?: string }>> = {
  Laptop,
  Monitor,
  Smartphone,
  Keyboard,
  Gamepad2,
  Wifi,
  HardDrive,
};

export function HomePage() {
  const [banners] = useState<Banner[]>(() => productService.getBanners());
  const [brands] = useState<BrandItem[]>(() => productService.getFeaturedBrands());
  const [categories, setCategories] = useState<Category[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [activeSlide, setActiveSlide] = useState(0);
  const [newsletterEmail, setNewsletterEmail] = useState('');
  const { showToast } = useToast();

  useEffect(() => {
    setLoading(true);
    setError('');
    Promise.all([productService.getCategories(), productService.getProducts()])
      .then(([cats, prods]) => {
        setCategories(cats);
        setProducts(prods);
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : 'Unable to load store catalog.');
      })
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (banners.length <= 1) return;
    const timer = setInterval(() => {
      setActiveSlide((prev) => (prev + 1) % banners.length);
    }, 6000);
    return () => clearInterval(timer);
  }, [banners.length]);

  const currentBanner = banners[activeSlide];

  const trendingProducts = products.filter((p) => p.trending).slice(0, 4);
  const newArrivals = products.filter((p) => p.newArrival).slice(0, 4);
  const specialOffers = products
    .filter((p) => getDiscountPercent(p) > 0 || p.specialOffer)
    .sort((a, b) => getDiscountPercent(b) - getDiscountPercent(a))
    .slice(0, 4);

  const handleNewsletter = (e: FormEvent) => {
    e.preventDefault();
    if (!newsletterEmail.trim()) return;
    showToast(`Subscribed ${newsletterEmail.trim()} to TechStore weekly deals!`);
    setNewsletterEmail('');
  };

  return (
    <div className="bg-white">
      {/* Hero Promotional Banner */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-6 pb-8">
        {currentBanner && (
          <div className={`relative rounded-3xl overflow-hidden bg-gradient-to-r ${currentBanner.accentGradient} text-white shadow-xl`}>
            <div className="grid grid-cols-1 lg:grid-cols-12 items-center min-h-[380px] lg:min-h-[430px]">
              <div className="lg:col-span-7 p-7 sm:p-10 lg:p-14 z-10">
                <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/15 backdrop-blur text-xs font-bold tracking-wider uppercase text-blue-100 mb-4">
                  <Sparkles className="w-3.5 h-3.5" />
                  {currentBanner.badge}
                </span>
                <h1 className="text-3xl sm:text-4xl lg:text-5xl font-extrabold tracking-tight leading-tight">
                  {currentBanner.title}
                </h1>
                <p className="mt-4 text-sm sm:text-base text-blue-100/90 max-w-xl leading-relaxed">
                  {currentBanner.subtitle}
                </p>
                <div className="mt-7 flex flex-wrap gap-3">
                  <Link
                    to={currentBanner.ctaLink}
                    className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-white text-blue-700 hover:bg-blue-50 font-bold text-sm shadow-sm transition-colors"
                  >
                    {currentBanner.ctaText}
                    <ArrowRight className="w-4 h-4" />
                  </Link>
                  {currentBanner.secondaryCtaText && currentBanner.secondaryCtaLink && (
                    <Link
                      to={currentBanner.secondaryCtaLink}
                      className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-white/15 hover:bg-white/25 text-white font-semibold text-sm backdrop-blur transition-colors"
                    >
                      {currentBanner.secondaryCtaText}
                    </Link>
                  )}
                </div>
              </div>

              <div className="lg:col-span-5 h-56 sm:h-72 lg:h-full relative overflow-hidden">
                <img
                  src={currentBanner.imageUrl}
                  alt={currentBanner.title}
                  onError={handleImageError}
                  className="w-full h-full object-cover opacity-90"
                />
                <div className="absolute inset-0 bg-gradient-to-t lg:bg-gradient-to-r from-slate-900/50 via-transparent to-transparent" />
              </div>
            </div>

            {banners.length > 1 && (
              <>
                <button
                  type="button"
                  onClick={() => setActiveSlide((prev) => (prev - 1 + banners.length) % banners.length)}
                  aria-label="Previous banner"
                  className="hidden sm:flex absolute left-3 top-1/2 -translate-y-1/2 w-10 h-10 rounded-full bg-white/20 hover:bg-white/35 backdrop-blur items-center justify-center text-white transition-colors"
                >
                  <ChevronLeft className="w-5 h-5" />
                </button>
                <button
                  type="button"
                  onClick={() => setActiveSlide((prev) => (prev + 1) % banners.length)}
                  aria-label="Next banner"
                  className="hidden sm:flex absolute right-3 top-1/2 -translate-y-1/2 w-10 h-10 rounded-full bg-white/20 hover:bg-white/35 backdrop-blur items-center justify-center text-white transition-colors"
                >
                  <ChevronRight className="w-5 h-5" />
                </button>
                <div className="absolute bottom-4 left-1/2 -translate-x-1/2 flex items-center gap-2">
                  {banners.map((b, idx) => (
                    <button
                      key={b.id}
                      type="button"
                      onClick={() => setActiveSlide(idx)}
                      aria-label={`Go to slide ${idx + 1}`}
                      className={`h-2 rounded-full transition-all ${
                        idx === activeSlide ? 'w-7 bg-white' : 'w-2 bg-white/45 hover:bg-white/75'
                      }`}
                    />
                  ))}
                </div>
              </>
            )}
          </div>
        )}

        {/* Value Props Strip */}
        <div className="mt-6 grid grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
          {[
            { icon: Truck, title: 'Islandwide Delivery', desc: 'Fast courier across Sri Lanka' },
            { icon: ShieldCheck, title: 'Official Warranty', desc: '100% genuine sealed products' },
            { icon: CreditCard, title: 'Flexible Payments', desc: 'COD, Card & Bank Transfer' },
            { icon: Headphones, title: 'Expert Support', desc: '7-day customer care assistance' },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.title}
                className="flex items-center gap-3 p-4 rounded-2xl bg-slate-50 border border-slate-200/80"
              >
                <div className="w-10 h-10 rounded-xl bg-blue-100 text-blue-600 flex items-center justify-center shrink-0">
                  <Icon className="w-5 h-5" />
                </div>
                <div className="min-w-0">
                  <p className="text-sm font-bold text-slate-900 truncate">{item.title}</p>
                  <p className="text-xs text-slate-500 truncate">{item.desc}</p>
                </div>
              </div>
            );
          })}
        </div>
      </section>

      {error && (
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pb-6">
          <div className="flex items-center gap-3 p-4 rounded-2xl bg-rose-50 border border-rose-200 text-sm text-rose-700">
            <AlertCircle className="w-5 h-5 shrink-0" />
            <span>{error}</span>
          </div>
        </div>
      )}

      {/* Featured Categories */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
        <div className="flex items-end justify-between gap-4 mb-6">
          <div>
            <h2 className="text-2xl font-extrabold text-slate-900 tracking-tight">Featured Categories</h2>
            <p className="text-sm text-slate-500 mt-1">Browse genuine tech gear organized by category</p>
          </div>
          <Link
            to="/products"
            className="text-sm font-semibold text-blue-600 hover:text-blue-700 inline-flex items-center gap-1 shrink-0"
          >
            View All <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {loading ? (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-7 gap-3 sm:gap-4">
            {[1, 2, 3, 4, 5, 6, 7].map((n) => (
              <div key={n} className="h-32 rounded-2xl bg-slate-100 animate-pulse" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-7 gap-3 sm:gap-4">
            {categories.map((cat) => {
              const Icon = CATEGORY_ICON_MAP[cat.iconName || 'Laptop'] || Laptop;
              return (
                <Link
                  key={cat.slug}
                  to={`/categories/${cat.slug}`}
                  className="group p-4 rounded-2xl bg-white border border-slate-200 hover:border-blue-400 hover:shadow-md hover:shadow-blue-900/5 transition-all text-center flex flex-col items-center"
                >
                  <div className="w-14 h-14 rounded-2xl bg-blue-50 text-blue-600 group-hover:bg-blue-600 group-hover:text-white flex items-center justify-center transition-colors mb-3">
                    <Icon className="w-7 h-7" />
                  </div>
                  <h3 className="text-sm font-bold text-slate-900 group-hover:text-blue-600 transition-colors leading-snug">
                    {cat.name}
                  </h3>
                  <span className="mt-1 text-xs text-slate-500">{cat.productCount} items</span>
                </Link>
              );
            })}
          </div>
        )}
      </section>

      {/* Trending Products */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
        <div className="flex items-end justify-between gap-4 mb-6">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center">
              <TrendingUp className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-2xl font-extrabold text-slate-900 tracking-tight">Trending Products</h2>
              <p className="text-sm text-slate-500">Most popular tech picks this week</p>
            </div>
          </div>
          <Link
            to="/products?sort=featured"
            className="text-sm font-semibold text-blue-600 hover:text-blue-700 inline-flex items-center gap-1 shrink-0"
          >
            Explore All <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {[1, 2, 3, 4].map((n) => (
              <div key={n} className="h-80 rounded-2xl bg-slate-100 animate-pulse" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {trendingProducts.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        )}
      </section>

      {/* Special Offers Banner & Section */}
      <section className="bg-slate-50 border-y border-slate-200/80 py-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-6">
            <div className="flex items-center gap-2.5">
              <div className="w-9 h-9 rounded-xl bg-blue-600 text-white flex items-center justify-center">
                <Tag className="w-5 h-5" />
              </div>
              <div>
                <h2 className="text-2xl font-extrabold text-slate-900 tracking-tight">Special Offers</h2>
                <p className="text-sm text-slate-500">Limited-time LKR discounts on top devices</p>
              </div>
            </div>
            <Link
              to="/products?offer=true"
              className="text-sm font-semibold text-blue-600 hover:text-blue-700 inline-flex items-center gap-1"
            >
              See All Deals <ArrowRight className="w-4 h-4" />
            </Link>
          </div>
          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
              {[1, 2, 3, 4].map((n) => (
                <div key={n} className="h-80 rounded-2xl bg-white border border-slate-200 animate-pulse" />
              ))}
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
              {specialOffers.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* New Arrivals */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="flex items-end justify-between gap-4 mb-6">
          <div>
            <h2 className="text-2xl font-extrabold text-slate-900 tracking-tight">New Arrivals</h2>
            <p className="text-sm text-slate-500 mt-1">Freshly stocked hardware and gadgets</p>
          </div>
          <Link
            to="/products?sort=newest"
            className="text-sm font-semibold text-blue-600 hover:text-blue-700 inline-flex items-center gap-1 shrink-0"
          >
            View Newest <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
        {loading ? (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {[1, 2, 3, 4].map((n) => (
              <div key={n} className="h-80 rounded-2xl bg-slate-100 animate-pulse" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {newArrivals.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        )}
      </section>

      {/* Featured Brands */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pb-12">
        <div className="text-center mb-7">
          <h2 className="text-2xl font-extrabold text-slate-900 tracking-tight">Featured Brands</h2>
          <p className="text-sm text-slate-500 mt-1">Shop directly by your favorite global tech manufacturers</p>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8 gap-3">
          {brands.map((brand) => (
            <Link
              key={brand.id}
              to={`/products?brand=${encodeURIComponent(brand.name)}`}
              className="group p-4 rounded-2xl border border-slate-200 bg-white hover:border-blue-400 hover:bg-blue-50/40 transition-all text-center"
            >
              <p className="text-base font-extrabold text-slate-800 group-hover:text-blue-600 transition-colors">
                {brand.name}
              </p>
              <p className="text-[11px] text-slate-500 mt-0.5 truncate">{brand.tagline}</p>
            </Link>
          ))}
        </div>
      </section>

      {/* Newsletter Section */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pb-14">
        <div className="rounded-3xl bg-gradient-to-r from-blue-600 to-indigo-700 p-8 sm:p-12 text-white flex flex-col lg:flex-row items-center justify-between gap-8 shadow-lg shadow-blue-600/15">
          <div className="max-w-xl text-center lg:text-left">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/15 text-xs font-semibold mb-3">
              <Mail className="w-3.5 h-3.5" />
              TechStore Weekly Alerts
            </div>
            <h2 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
              Get Exclusive Flash Deals &amp; Restock Alerts
            </h2>
            <p className="mt-2 text-sm text-blue-100">
              Join 15,000+ Sri Lankan tech enthusiasts receiving price drops on laptops, phones, and PC hardware.
            </p>
          </div>
          <form onSubmit={handleNewsletter} className="w-full max-w-md flex flex-col sm:flex-row gap-3">
            <input
              type="email"
              required
              value={newsletterEmail}
              onChange={(e) => setNewsletterEmail(e.target.value)}
              placeholder="Enter your email address"
              className="flex-1 px-4 py-3 rounded-xl bg-white text-slate-900 placeholder:text-slate-400 text-sm focus:outline-none focus:ring-2 focus:ring-blue-300"
            />
            <button
              type="submit"
              className="px-6 py-3 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-semibold text-sm transition-colors shrink-0"
            >
              Subscribe
            </button>
          </form>
        </div>
      </section>
    </div>
  );
}
