import { useEffect, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  ChevronRight,
  Heart,
  Minus,
  Plus,
  ShieldCheck,
  ShoppingCart,
  Star,
  Truck,
  Zap,
} from 'lucide-react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ProductCard } from '../../components/product/ProductCard';
import { useCart } from '../../context/CartContext';
import { useToast } from '../../context/ToastContext';
import { useWishlist } from '../../context/WishlistContext';
import { productService } from '../../services/productService';
import {
  formatLKR,
  getDiscountPercent,
  getEffectivePrice,
  handleImageError,
} from '../../utils/formatters';
import type { Product } from '../../types';

export function ProductDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const [product, setProduct] = useState<Product | null>(null);
  const [related, setRelated] = useState<Product[]>([]);
  const [selectedImage, setSelectedImage] = useState(0);
  const [quantity, setQuantity] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const { addToCart } = useCart();
  const { isWishlisted, toggleWishlist } = useWishlist();
  const { showToast } = useToast();
  const navigate = useNavigate();

  useEffect(() => {
    if (!slug) return;
    setLoading(true);
    setError('');
    setSelectedImage(0);
    setQuantity(1);
    productService
      .getProductBySlug(slug)
      .then(async (found) => {
        setProduct(found);
        const rel = await productService.getRelatedProducts(found);
        setRelated(rel);
      })
      .catch((err) => {
        setProduct(null);
        setError(err instanceof Error ? err.message : 'Unable to load product details');
      })
      .finally(() => setLoading(false));
  }, [slug]);

  if (loading) {
    return (
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-10">
          <div className="aspect-square rounded-3xl bg-slate-100 animate-pulse" />
          <div className="space-y-4">
            <div className="h-8 w-3/4 bg-slate-100 rounded animate-pulse" />
            <div className="h-6 w-1/3 bg-slate-100 rounded animate-pulse" />
            <div className="h-32 bg-slate-100 rounded animate-pulse" />
          </div>
        </div>
      </div>
    );
  }

  if (!product) {
    return (
      <div className="max-w-3xl mx-auto px-4 py-20 text-center">
        {error && (
          <div className="mb-4 inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-rose-50 text-rose-700 text-sm">
            <AlertCircle className="w-4 h-4" />
            {error}
          </div>
        )}
        <h1 className="text-2xl font-extrabold text-slate-900">Product Not Found</h1>
        <p className="text-sm text-slate-500 mt-2">
          The product you are looking for may have been removed or is unavailable.
        </p>
        <Link
          to="/products"
          className="mt-6 inline-block px-6 py-3 rounded-xl bg-blue-600 text-white text-sm font-semibold"
        >
          Browse Catalog
        </Link>
      </div>
    );
  }

  const gallery = product.galleryImages.length > 0 ? product.galleryImages : [product.imageUrl];
  const effectivePrice = getEffectivePrice(product);
  const discountPercent = getDiscountPercent(product);
  const outOfStock = product.stockQuantity <= 0;
  const wishlisted = isWishlisted(product.id);

  const handleAddToCart = async () => {
    if (outOfStock) return;
    const ok = await addToCart(product, quantity);
    if (ok) {
      showToast(`Added ${quantity} × "${product.name}" to your cart`);
    }
  };

  const handleBuyNow = async () => {
    if (outOfStock) return;
    const ok = await addToCart(product, quantity);
    if (ok) {
      navigate('/checkout');
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <nav className="flex items-center gap-1.5 text-xs sm:text-sm text-slate-500 mb-6 flex-wrap">
        <Link to="/" className="hover:text-blue-600">
          Home
        </Link>
        <ChevronRight className="w-4 h-4" />
        <Link to={`/categories/${product.categorySlug}`} className="hover:text-blue-600">
          {product.categoryName}
        </Link>
        <ChevronRight className="w-4 h-4" />
        <span className="text-slate-900 font-medium truncate">{product.name}</span>
      </nav>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-12">
        <div className="lg:col-span-6 space-y-4">
          <div className="relative aspect-[4/3] rounded-3xl overflow-hidden bg-slate-50 border border-slate-200">
            <img
              src={gallery[selectedImage] ?? product.imageUrl}
              alt={product.name}
              onError={handleImageError}
              className="w-full h-full object-cover"
            />
            {discountPercent > 0 && (
              <span className="absolute top-4 left-4 px-3 py-1 rounded-full bg-blue-600 text-white text-xs font-bold shadow">
                SAVE {discountPercent}%
              </span>
            )}
          </div>

          {gallery.length > 1 && (
            <div className="flex items-center gap-3 overflow-x-auto pb-1">
              {gallery.map((img, idx) => (
                <button
                  key={`${img}-${idx}`}
                  type="button"
                  onClick={() => setSelectedImage(idx)}
                  className={`w-20 h-20 rounded-xl overflow-hidden border-2 transition-all shrink-0 ${
                    selectedImage === idx
                      ? 'border-blue-600 ring-2 ring-blue-600/20'
                      : 'border-slate-200 opacity-70 hover:opacity-100'
                  }`}
                >
                  <img
                    src={img}
                    alt={`${product.name} view ${idx + 1}`}
                    onError={handleImageError}
                    className="w-full h-full object-cover"
                  />
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="lg:col-span-6 flex flex-col">
          <div className="flex items-center justify-between gap-4">
            <span className="inline-flex items-center px-3 py-1 rounded-full bg-blue-50 text-blue-700 text-xs font-bold uppercase tracking-wider">
              {product.brand}
            </span>
            <span className="text-xs text-slate-400 font-mono">SKU: {product.sku}</span>
          </div>

          <h1 className="mt-3 text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
            {product.name}
          </h1>

          <div className="mt-3 flex items-center gap-4 text-sm">
            <div className="flex items-center gap-1 text-amber-500 font-semibold">
              <Star className="w-4 h-4 fill-current" />
              <span className="text-slate-900">{product.rating.toFixed(1)}</span>
              <span className="text-slate-400 font-normal">({product.reviewCount} reviews)</span>
            </div>
            <span className="text-slate-300">|</span>
            {outOfStock ? (
              <span className="text-rose-600 font-semibold">Out of Stock</span>
            ) : product.stockQuantity <= product.lowStockThreshold ? (
              <span className="text-amber-600 font-semibold">
                Low Stock ({product.stockQuantity} units remaining)
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 text-emerald-600 font-semibold">
                <CheckCircle2 className="w-4 h-4" />
                In Stock ({product.stockQuantity} available)
              </span>
            )}
          </div>

          <div className="mt-6 p-5 rounded-2xl bg-slate-50 border border-slate-200">
            <div className="flex items-baseline gap-3 flex-wrap">
              <span className="text-3xl font-extrabold text-slate-900">{formatLKR(effectivePrice)}</span>
              {discountPercent > 0 && (
                <>
                  <span className="text-lg text-slate-400 line-through">{formatLKR(product.price)}</span>
                  <span className="px-2.5 py-0.5 rounded-full bg-emerald-100 text-emerald-700 text-xs font-bold">
                    You save {formatLKR(product.price - effectivePrice)}
                  </span>
                </>
              )}
            </div>
            <p className="mt-2 text-xs text-slate-500">
              Inclusive of taxes • 0% installment plans available on leading Sri Lankan credit cards
            </p>
          </div>

          <p className="mt-5 text-sm sm:text-base text-slate-600 leading-relaxed">{product.description}</p>

          <div className="mt-6 pt-6 border-t border-slate-200 space-y-4">
            <div className="flex flex-wrap items-center gap-4">
              <div className="flex items-center border border-slate-300 rounded-xl bg-white">
                <button
                  type="button"
                  disabled={outOfStock || quantity <= 1}
                  onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                  className="p-3 text-slate-600 hover:text-slate-900 disabled:opacity-40"
                  aria-label="Decrease quantity"
                >
                  <Minus className="w-4 h-4" />
                </button>
                <span className="w-12 text-center text-sm font-bold text-slate-900">{quantity}</span>
                <button
                  type="button"
                  disabled={outOfStock || quantity >= product.stockQuantity}
                  onClick={() => setQuantity((q) => Math.min(product.stockQuantity, q + 1))}
                  className="p-3 text-slate-600 hover:text-slate-900 disabled:opacity-40"
                  aria-label="Increase quantity"
                >
                  <Plus className="w-4 h-4" />
                </button>
              </div>

              <button
                type="button"
                disabled={outOfStock}
                onClick={handleAddToCart}
                className="flex-1 min-w-[180px] inline-flex items-center justify-center gap-2 py-3.5 px-6 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:bg-slate-200 disabled:text-slate-400 text-white font-bold text-sm shadow-sm shadow-blue-600/20 transition-colors"
              >
                <ShoppingCart className="w-4 h-4" />
                {outOfStock ? 'Out of Stock' : 'Add to Cart'}
              </button>

              <button
                type="button"
                onClick={() => {
                  const added = toggleWishlist(product.id);
                  showToast(added ? 'Saved to wishlist' : 'Removed from wishlist', 'info');
                }}
                aria-label="Toggle wishlist"
                className={`p-3.5 rounded-xl border transition-colors ${
                  wishlisted
                    ? 'border-rose-300 bg-rose-50 text-rose-600'
                    : 'border-slate-300 text-slate-600 hover:bg-slate-50'
                }`}
              >
                <Heart className={`w-5 h-5 ${wishlisted ? 'fill-current' : ''}`} />
              </button>
            </div>

            {!outOfStock && (
              <button
                type="button"
                onClick={handleBuyNow}
                className="w-full inline-flex items-center justify-center gap-2 py-3 px-6 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-semibold text-sm transition-colors"
              >
                <Zap className="w-4 h-4 text-blue-400" />
                Buy Now — Express Checkout
              </button>
            )}
          </div>

          <div className="mt-6 grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="flex items-center gap-3 p-3.5 rounded-xl border border-slate-200 bg-white">
              <ShieldCheck className="w-5 h-5 text-blue-600 shrink-0" />
              <div className="text-xs">
                <p className="font-bold text-slate-900">{product.warrantyMonths}-Month Official Warranty</p>
                <p className="text-slate-500">Covered by TechStore Care</p>
              </div>
            </div>
            <div className="flex items-center gap-3 p-3.5 rounded-xl border border-slate-200 bg-white">
              <Truck className="w-5 h-5 text-blue-600 shrink-0" />
              <div className="text-xs">
                <p className="font-bold text-slate-900">Islandwide Delivery</p>
                <p className="text-slate-500">Free above Rs. 50,000 or Colombo Pickup</p>
              </div>
            </div>
          </div>
        </div>
      </div>

      {Object.keys(product.specifications).length > 0 && (
        <section className="mt-12 bg-white rounded-3xl border border-slate-200 p-6 sm:p-8">
          <h2 className="text-xl font-extrabold text-slate-900 mb-5">Technical Specifications</h2>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-x-8 gap-y-3">
            {Object.entries(product.specifications).map(([key, value]) => (
              <div
                key={key}
                className="flex items-center justify-between gap-4 py-2.5 border-b border-slate-100 text-sm"
              >
                <span className="font-medium text-slate-500">{key}</span>
                <span className="font-semibold text-slate-900 text-right">{value}</span>
              </div>
            ))}
          </div>
        </section>
      )}

      {related.length > 0 && (
        <section className="mt-12">
          <h2 className="text-2xl font-extrabold text-slate-900 mb-6">Related Products</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {related.map((item) => (
              <ProductCard key={item.id} product={item} />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
