import { Heart, ShoppingCart, Star } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useCart } from '../../context/CartContext';
import { useWishlist } from '../../context/WishlistContext';
import { useToast } from '../../context/ToastContext';
import {
  formatLKR,
  getDiscountPercent,
  getEffectivePrice,
  handleImageError,
} from '../../utils/formatters';
import type { Product } from '../../types';

interface ProductCardProps {
  product: Product;
}

export function ProductCard({ product }: ProductCardProps) {
  const { addToCart } = useCart();
  const { isWishlisted, toggleWishlist } = useWishlist();
  const { showToast } = useToast();

  const effectivePrice = getEffectivePrice(product);
  const discountPercent = getDiscountPercent(product);
  const wishlisted = isWishlisted(product.id);
  const outOfStock = product.stockQuantity <= 0;

  const handleAddToCart = async (e: React.MouseEvent) => {
    e.preventDefault();
    e.stopPropagation();
    if (outOfStock) return;
    const ok = await addToCart(product, 1);
    if (ok) {
      showToast(`Added "${product.name}" to cart`);
    }
  };

  const handleWishlist = (e: React.MouseEvent) => {
    e.preventDefault();
    e.stopPropagation();
    const added = toggleWishlist(product.id);
    showToast(added ? 'Saved to wishlist' : 'Removed from wishlist', 'info');
  };

  return (
    <div className="group bg-white rounded-2xl border border-slate-200/90 hover:border-blue-300 hover:shadow-lg hover:shadow-blue-900/5 transition-all duration-200 flex flex-col overflow-hidden">
      <Link to={`/products/${product.slug}`} className="relative block bg-slate-50 aspect-[4/3] overflow-hidden">
        <img
          src={product.imageUrl}
          alt={product.name}
          onError={handleImageError}
          loading="lazy"
          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
        />

        {/* Badges */}
        <div className="absolute top-3 left-3 flex flex-col gap-1.5">
          {discountPercent > 0 && (
            <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold bg-blue-600 text-white shadow-sm">
              -{discountPercent}% OFF
            </span>
          )}
          {product.newArrival && discountPercent === 0 && (
            <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold bg-slate-900 text-white shadow-sm">
              NEW
            </span>
          )}
          {outOfStock && (
            <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold bg-rose-600 text-white shadow-sm">
              Out of Stock
            </span>
          )}
        </div>

        {/* Wishlist button */}
        <button
          type="button"
          onClick={handleWishlist}
          aria-label={wishlisted ? 'Remove from wishlist' : 'Add to wishlist'}
          className={`absolute top-3 right-3 w-9 h-9 rounded-full flex items-center justify-center border shadow-sm transition-colors ${
            wishlisted
              ? 'bg-rose-50 border-rose-200 text-rose-600'
              : 'bg-white/90 backdrop-blur border-slate-200 text-slate-500 hover:text-rose-600 hover:bg-white'
          }`}
        >
          <Heart className={`w-4 h-4 ${wishlisted ? 'fill-current' : ''}`} />
        </button>
      </Link>

      <div className="p-4 flex flex-col flex-1">
        <div className="flex items-center justify-between gap-2 mb-1.5">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-blue-600">
            {product.brand}
          </span>
          <div className="flex items-center gap-1 text-xs text-slate-500">
            <Star className="w-3.5 h-3.5 fill-amber-400 text-amber-400" />
            <span className="font-medium text-slate-700">{product.rating.toFixed(1)}</span>
          </div>
        </div>

        <Link
          to={`/products/${product.slug}`}
          className="text-sm font-semibold text-slate-900 group-hover:text-blue-600 transition-colors line-clamp-2 min-h-[2.5rem]"
        >
          {product.name}
        </Link>

        <p className="text-xs text-slate-500 mt-1 line-clamp-1">{product.categoryName}</p>

        <div className="mt-auto pt-3">
          <div className="flex items-baseline gap-2 flex-wrap">
            <span className="text-lg font-bold text-slate-900">{formatLKR(effectivePrice)}</span>
            {discountPercent > 0 && (
              <span className="text-xs text-slate-400 line-through">{formatLKR(product.price)}</span>
            )}
          </div>

          <div className="mt-1 mb-3 flex items-center justify-between text-[11px]">
            {outOfStock ? (
              <span className="text-rose-600 font-medium">Currently unavailable</span>
            ) : product.stockQuantity <= product.lowStockThreshold ? (
              <span className="text-amber-600 font-medium">Only {product.stockQuantity} left</span>
            ) : (
              <span className="text-emerald-600 font-medium">In Stock • {product.warrantyMonths}M Warranty</span>
            )}
          </div>

          <button
            type="button"
            disabled={outOfStock}
            onClick={handleAddToCart}
            className={`w-full inline-flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl text-sm font-semibold transition-colors ${
              outOfStock
                ? 'bg-slate-100 text-slate-400 cursor-not-allowed'
                : 'bg-blue-600 text-white hover:bg-blue-700 active:bg-blue-800 shadow-sm shadow-blue-600/15'
            }`}
          >
            <ShoppingCart className="w-4 h-4" />
            {outOfStock ? 'Out of Stock' : 'Add to Cart'}
          </button>
        </div>
      </div>
    </div>
  );
}
