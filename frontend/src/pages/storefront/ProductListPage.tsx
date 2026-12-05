import { useEffect, useState } from 'react';
import { AlertCircle, Filter, RotateCcw, Search, SlidersHorizontal, X } from 'lucide-react';
import { useParams, useSearchParams } from 'react-router-dom';
import { ProductCard } from '../../components/product/ProductCard';
import { productService } from '../../services/productService';
import type { Category, Product, ProductQueryParams } from '../../types';

const PRICE_PRESETS = [
  { label: 'Under Rs. 50,000', min: undefined, max: 50000 },
  { label: 'Rs. 50,000 - Rs. 150,000', min: 50000, max: 150000 },
  { label: 'Rs. 150,000 - Rs. 350,000', min: 150000, max: 350000 },
  { label: 'Above Rs. 350,000', min: 350000, max: undefined },
];

export function ProductListPage() {
  const { slug: routeCategorySlug } = useParams<{ slug?: string }>();
  const [searchParams, setSearchParams] = useSearchParams();

  const [categories, setCategories] = useState<Category[]>([]);
  const [brands, setBrands] = useState<string[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [mobileFilterOpen, setMobileFilterOpen] = useState(false);

  const [search, setSearch] = useState(searchParams.get('q') ?? '');
  const [selectedCategory, setSelectedCategory] = useState(routeCategorySlug ?? searchParams.get('category') ?? 'all');
  const [selectedBrand, setSelectedBrand] = useState(searchParams.get('brand') ?? 'all');
  const [minPrice, setMinPrice] = useState<string>(searchParams.get('minPrice') ?? '');
  const [maxPrice, setMaxPrice] = useState<string>(searchParams.get('maxPrice') ?? '');
  const [inStockOnly, setInStockOnly] = useState(searchParams.get('inStock') === 'true');
  const [specialOfferOnly, setSpecialOfferOnly] = useState(searchParams.get('offer') === 'true');
  const [sort, setSort] = useState<ProductQueryParams['sort']>(
    (searchParams.get('sort') as ProductQueryParams['sort']) || 'featured'
  );

  useEffect(() => {
    setSelectedCategory(routeCategorySlug ?? searchParams.get('category') ?? 'all');
    setSearch(searchParams.get('q') ?? '');
    setSelectedBrand(searchParams.get('brand') ?? 'all');
    setSpecialOfferOnly(searchParams.get('offer') === 'true');
    const urlSort = searchParams.get('sort') as ProductQueryParams['sort'] | null;
    if (urlSort) setSort(urlSort);
  }, [routeCategorySlug, searchParams]);

  useEffect(() => {
    Promise.all([productService.getCategories(), productService.getBrands()])
      .then(([cats, brandList]) => {
        setCategories(cats);
        setBrands(brandList);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    setLoading(true);
    setError('');
    productService
      .getProducts({
        search,
        category: selectedCategory,
        brand: selectedBrand,
        minPrice: minPrice ? Number(minPrice) : undefined,
        maxPrice: maxPrice ? Number(maxPrice) : undefined,
        inStockOnly,
        specialOfferOnly,
        sort,
      })
      .then((res) => setProducts(res))
      .catch((err) => setError(err instanceof Error ? err.message : 'Unable to load products'))
      .finally(() => setLoading(false));
  }, [search, selectedCategory, selectedBrand, minPrice, maxPrice, inStockOnly, specialOfferOnly, sort]);

  const activeCategoryObj = categories.find((c) => c.slug === selectedCategory);

  const resetFilters = () => {
    setSearch('');
    setSelectedCategory(routeCategorySlug ?? 'all');
    setSelectedBrand('all');
    setMinPrice('');
    setMaxPrice('');
    setInStockOnly(false);
    setSpecialOfferOnly(false);
    setSort('featured');
    setSearchParams({});
  };

  const filterSidebar = (
    <div className="space-y-6">
      <div>
        <label className="block text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
          Search Keywords
        </label>
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Model, brand, SKU..."
            className="w-full pl-9 pr-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:bg-white focus:border-blue-600"
          />
        </div>
      </div>

      <div>
        <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2.5">Category</h3>
        <div className="space-y-1">
          <button
            type="button"
            onClick={() => setSelectedCategory('all')}
            className={`w-full text-left px-3 py-2 rounded-xl text-sm transition-colors ${
              selectedCategory === 'all'
                ? 'bg-blue-600 text-white font-semibold'
                : 'text-slate-700 hover:bg-slate-100'
            }`}
          >
            All Categories
          </button>
          {categories.map((cat) => (
            <button
              key={cat.slug}
              type="button"
              onClick={() => setSelectedCategory(cat.slug)}
              className={`w-full flex items-center justify-between px-3 py-2 rounded-xl text-sm transition-colors ${
                selectedCategory === cat.slug
                  ? 'bg-blue-600 text-white font-semibold'
                  : 'text-slate-700 hover:bg-slate-100'
              }`}
            >
              <span className="truncate">{cat.name}</span>
              <span
                className={`text-xs ${
                  selectedCategory === cat.slug ? 'text-blue-100' : 'text-slate-400'
                }`}
              >
                {cat.productCount}
              </span>
            </button>
          ))}
        </div>
      </div>

      <div>
        <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2.5">Price Range (LKR)</h3>
        <div className="grid grid-cols-2 gap-2 mb-3">
          <input
            type="number"
            min={0}
            value={minPrice}
            onChange={(e) => setMinPrice(e.target.value)}
            placeholder="Min Rs."
            className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:bg-white focus:border-blue-600"
          />
          <input
            type="number"
            min={0}
            value={maxPrice}
            onChange={(e) => setMaxPrice(e.target.value)}
            placeholder="Max Rs."
            className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:bg-white focus:border-blue-600"
          />
        </div>
        <div className="space-y-1">
          {PRICE_PRESETS.map((preset) => (
            <button
              key={preset.label}
              type="button"
              onClick={() => {
                setMinPrice(preset.min ? String(preset.min) : '');
                setMaxPrice(preset.max ? String(preset.max) : '');
              }}
              className="w-full text-left px-2.5 py-1.5 rounded-lg text-xs text-slate-600 hover:bg-blue-50 hover:text-blue-700 transition-colors"
            >
              {preset.label}
            </button>
          ))}
        </div>
      </div>

      <div>
        <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2.5">Brand</h3>
        <select
          value={selectedBrand}
          onChange={(e) => setSelectedBrand(e.target.value)}
          className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:bg-white focus:border-blue-600"
        >
          <option value="all">All Brands</option>
          {brands.map((brand) => (
            <option key={brand} value={brand}>
              {brand}
            </option>
          ))}
        </select>
      </div>

      <div className="space-y-2.5 pt-2 border-t border-slate-100">
        <label className="flex items-center gap-2.5 text-sm text-slate-700 cursor-pointer">
          <input
            type="checkbox"
            checked={inStockOnly}
            onChange={(e) => setInStockOnly(e.target.checked)}
            className="w-4 h-4 rounded border-slate-300 text-blue-600 focus:ring-blue-500"
          />
          In Stock Only
        </label>
        <label className="flex items-center gap-2.5 text-sm text-slate-700 cursor-pointer">
          <input
            type="checkbox"
            checked={specialOfferOnly}
            onChange={(e) => setSpecialOfferOnly(e.target.checked)}
            className="w-4 h-4 rounded border-slate-300 text-blue-600 focus:ring-blue-500"
          />
          Special Offers &amp; Discounts
        </label>
      </div>

      <button
        type="button"
        onClick={resetFilters}
        className="w-full inline-flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl border border-slate-300 text-sm font-semibold text-slate-700 hover:bg-slate-50 transition-colors"
      >
        <RotateCcw className="w-4 h-4" />
        Reset Filters
      </button>
    </div>
  );

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="pb-6 mb-6 border-b border-slate-200 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-blue-600 mb-1">
            TechStore Catalog
          </p>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
            {specialOfferOnly && !activeCategoryObj
              ? 'Special Offers & Deals'
              : activeCategoryObj?.name ?? 'All Technology Products'}
          </h1>
          {activeCategoryObj && (
            <p className="text-sm text-slate-500 mt-1">{activeCategoryObj.description}</p>
          )}
        </div>

        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => setMobileFilterOpen(true)}
            className="lg:hidden inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-300 text-sm font-semibold text-slate-700 bg-white"
          >
            <SlidersHorizontal className="w-4 h-4" />
            Filters
          </button>

          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-500 hidden sm:inline">Sort by:</span>
            <select
              value={sort}
              onChange={(e) => setSort(e.target.value as ProductQueryParams['sort'])}
              className="px-3 py-2.5 text-sm font-medium bg-white border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
            >
              <option value="featured">Featured</option>
              <option value="price-asc">Price: Low to High</option>
              <option value="price-desc">Price: High to Low</option>
              <option value="newest">Newest Arrivals</option>
              <option value="discount">Biggest Savings</option>
            </select>
          </div>
        </div>
      </div>

      {error && (
        <div className="mb-6 flex items-center gap-3 p-4 rounded-2xl bg-rose-50 border border-rose-200 text-sm text-rose-700">
          <AlertCircle className="w-5 h-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="flex gap-8">
        <aside className="hidden lg:block w-64 shrink-0">
          <div className="sticky top-28 bg-white rounded-2xl border border-slate-200 p-5">
            <div className="flex items-center gap-2 pb-4 mb-4 border-b border-slate-100">
              <Filter className="w-4 h-4 text-blue-600" />
              <h2 className="text-sm font-bold text-slate-900">Filter Products</h2>
            </div>
            {filterSidebar}
          </div>
        </aside>

        {mobileFilterOpen && (
          <div className="fixed inset-0 z-50 lg:hidden flex">
            <div className="fixed inset-0 bg-slate-900/50" onClick={() => setMobileFilterOpen(false)} />
            <div className="relative z-10 w-80 max-w-[85vw] bg-white h-full overflow-y-auto p-5">
              <div className="flex items-center justify-between pb-4 mb-4 border-b border-slate-200">
                <h2 className="text-base font-bold text-slate-900">Filter Products</h2>
                <button
                  type="button"
                  onClick={() => setMobileFilterOpen(false)}
                  className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
              {filterSidebar}
            </div>
          </div>
        )}

        <div className="flex-1 min-w-0">
          <div className="mb-4 flex items-center justify-between text-sm text-slate-600">
            <span>
              Showing <strong className="text-slate-900">{products.length}</strong> products
              {search ? ` for "${search}"` : ''}
            </span>
          </div>

          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-5">
              {[1, 2, 3, 4, 5, 6].map((n) => (
                <div key={n} className="h-80 rounded-2xl bg-slate-100 animate-pulse" />
              ))}
            </div>
          ) : products.length === 0 ? (
            <div className="text-center py-16 px-4 rounded-2xl border border-dashed border-slate-300 bg-slate-50/50">
              <p className="text-lg font-bold text-slate-800">No matching products found</p>
              <p className="text-sm text-slate-500 mt-1">
                Try adjusting your search keywords, price range, or category filters.
              </p>
              <button
                type="button"
                onClick={resetFilters}
                className="mt-5 inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold"
              >
                <RotateCcw className="w-4 h-4" />
                Clear All Filters
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-5">
              {products.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
