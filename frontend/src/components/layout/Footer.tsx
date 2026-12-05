import { useEffect, useState } from 'react';
import { Mail, MapPin, Phone, ShieldCheck } from 'lucide-react';
import { Link } from 'react-router-dom';
import { productService } from '../../services/productService';
import type { Category } from '../../types';
import { TechStoreLogo } from '../common/TechStoreLogo';

export function Footer() {
  const [categories, setCategories] = useState<Category[]>([]);

  useEffect(() => {
    productService
      .getCategories()
      .then(setCategories)
      .catch(() => {});
  }, []);

  return (
    <footer className="bg-slate-900 text-slate-300 border-t border-slate-800">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 lg:py-16">
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-10">
          <div>
            <TechStoreLogo variant="light" />
            <p className="mt-4 text-sm text-slate-400 leading-relaxed">
              Your trusted Sri Lankan destination for genuine laptops, custom desktops, smartphones, gaming gear, and enterprise networking with official warranty support.
            </p>
            <div className="mt-5 inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-800 text-xs font-medium text-blue-300">
              <ShieldCheck className="w-4 h-4" />
              Authorized Tech Retailer
            </div>
          </div>

          <div>
            <h3 className="text-sm font-bold uppercase tracking-wider text-white mb-4">Categories</h3>
            <ul className="space-y-2.5 text-sm">
              {categories.map((cat) => (
                <li key={cat.slug}>
                  <Link to={`/categories/${cat.slug}`} className="hover:text-blue-400 transition-colors">
                    {cat.name}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h3 className="text-sm font-bold uppercase tracking-wider text-white mb-4">Customer Service</h3>
            <ul className="space-y-2.5 text-sm">
              <li>
                <Link to="/products?offer=true" className="hover:text-blue-400 transition-colors">
                  Special Offers &amp; Deals
                </Link>
              </li>
              <li>
                <Link to="/cart" className="hover:text-blue-400 transition-colors">
                  Shopping Cart
                </Link>
              </li>
              <li>
                <Link to="/orders" className="hover:text-blue-400 transition-colors">
                  Track My Orders
                </Link>
              </li>
              <li>
                <Link to="/profile" className="hover:text-blue-400 transition-colors">
                  Account Profile
                </Link>
              </li>
              <li>
                <Link to="/wishlist" className="hover:text-blue-400 transition-colors">
                  Saved Wishlist
                </Link>
              </li>
            </ul>
          </div>

          <div>
            <h3 className="text-sm font-bold uppercase tracking-wider text-white mb-4">Showroom &amp; Support</h3>
            <ul className="space-y-3 text-sm text-slate-400">
              <li className="flex items-start gap-2.5">
                <MapPin className="w-4 h-4 text-blue-400 shrink-0 mt-0.5" />
                <span>105 Havelock Road, Colombo 05, Sri Lanka</span>
              </li>
              <li className="flex items-center gap-2.5">
                <Phone className="w-4 h-4 text-blue-400 shrink-0" />
                <span>+94 11 234 5678 / +94 77 456 7890</span>
              </li>
              <li className="flex items-center gap-2.5">
                <Mail className="w-4 h-4 text-blue-400 shrink-0" />
                <span>support@techstore.lk</span>
              </li>
            </ul>
            <div className="mt-5 flex flex-wrap gap-2">
              <span className="px-2.5 py-1 rounded bg-slate-800 text-xs font-semibold text-slate-200">VISA</span>
              <span className="px-2.5 py-1 rounded bg-slate-800 text-xs font-semibold text-slate-200">Mastercard</span>
              <span className="px-2.5 py-1 rounded bg-slate-800 text-xs font-semibold text-slate-200">Cash on Delivery</span>
            </div>
          </div>
        </div>

        <div className="mt-12 pt-8 border-t border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-500">
          <p>© {new Date().getFullYear()} TechStore Sri Lanka. All rights reserved.</p>
          <p>Cloud Computing Mini Project • React + Spring Boot + MySQL</p>
        </div>
      </div>
    </footer>
  );
}
