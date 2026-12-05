import { useEffect, useState, type FormEvent } from 'react';
import { Heart, LayoutDashboard, MapPin, Package, Plus, Save, Trash2, User as UserIcon } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { addressService } from '../../services/addressService';
import type { Address } from '../../types';

export function ProfilePage() {
  const { user, isAdmin, updateProfile } = useAuth();
  const { showToast } = useToast();

  const [fullName, setFullName] = useState(user?.fullName ?? '');
  const [phone, setPhone] = useState(user?.phone ?? '');
  const [saving, setSaving] = useState(false);

  const [addresses, setAddresses] = useState<Address[]>([]);
  const [addrLabel, setAddrLabel] = useState('Home');
  const [streetAddress, setStreetAddress] = useState('');
  const [city, setCity] = useState('Colombo');
  const [postalCode, setPostalCode] = useState('00300');
  const [addingAddr, setAddingAddr] = useState(false);

  const loadAddresses = () => {
    addressService
      .getMyAddresses()
      .then(setAddresses)
      .catch(() => {});
  };

  useEffect(() => {
    loadAddresses();
  }, []);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await updateProfile({ fullName, phone });
      showToast('Profile details updated!');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to update profile', 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleAddAddress = async (e: FormEvent) => {
    e.preventDefault();
    if (!user) return;
    setAddingAddr(true);
    try {
      await addressService.createAddress({
        label: addrLabel,
        recipientName: fullName || user.fullName,
        phone: phone || user.phone,
        streetAddress,
        city,
        postalCode,
        defaultAddress: addresses.length === 0,
      });
      setStreetAddress('');
      showToast('Shipping address saved!');
      loadAddresses();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to save address', 'error');
    } finally {
      setAddingAddr(false);
    }
  };

  const handleDeleteAddress = async (id: number) => {
    try {
      await addressService.deleteAddress(id);
      showToast('Address removed', 'info');
      loadAddresses();
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Unable to delete address', 'error');
    }
  };

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4 pb-6 border-b border-slate-200">
        <div className="flex items-center gap-3.5">
          <div className="w-14 h-14 rounded-2xl bg-blue-600 text-white flex items-center justify-center text-xl font-extrabold">
            {user?.fullName.charAt(0).toUpperCase()}
          </div>
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900">{user?.fullName}</h1>
            <p className="text-sm text-slate-500">
              {user?.email} • <span className="text-blue-600 font-semibold">{user?.role}</span>
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <Link
            to="/orders"
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl border border-slate-200 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            <Package className="w-4 h-4 text-blue-600" />
            My Orders
          </Link>
          <Link
            to="/wishlist"
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl border border-slate-200 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            <Heart className="w-4 h-4 text-rose-500" />
            Wishlist
          </Link>
          {isAdmin && (
            <Link
              to="/admin"
              className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-blue-600 text-white text-sm font-semibold hover:bg-blue-700"
            >
              <LayoutDashboard className="w-4 h-4" />
              Admin
            </Link>
          )}
        </div>
      </div>

      {/* Personal Info */}
      <form onSubmit={handleSubmit} className="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 space-y-5">
        <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
          <UserIcon className="w-5 h-5 text-blue-600" />
          Account Details
        </h2>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Full Name</label>
            <input
              type="text"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1">Phone Number</label>
            <input
              type="tel"
              required
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              className="w-full px-3.5 py-2.5 text-sm border border-slate-300 rounded-xl focus:outline-none focus:border-blue-600"
            />
          </div>
        </div>

        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white text-sm font-bold transition-colors"
        >
          <Save className="w-4 h-4" />
          {saving ? 'Saving...' : 'Save Account Details'}
        </button>
      </form>

      {/* Saved Addresses */}
      <div className="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 space-y-6">
        <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
          <MapPin className="w-5 h-5 text-blue-600" />
          Saved Shipping Addresses
        </h2>

        {addresses.length > 0 && (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {addresses.map((addr) => (
              <div key={addr.id} className="p-4 rounded-2xl border border-slate-200 bg-slate-50 flex justify-between gap-3">
                <div className="text-sm">
                  <span className="inline-block px-2 py-0.5 rounded bg-blue-100 text-blue-700 text-xs font-bold mb-1">
                    {addr.label}
                  </span>
                  <p className="font-semibold text-slate-900">{addr.streetAddress}</p>
                  <p className="text-xs text-slate-500">
                    {addr.city}, {addr.postalCode} • {addr.phone}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => handleDeleteAddress(addr.id)}
                  className="p-1.5 h-fit rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                  aria-label="Delete address"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        )}

        <form onSubmit={handleAddAddress} className="pt-4 border-t border-slate-100 space-y-4">
          <p className="text-sm font-bold text-slate-800">Add New Address</p>
          <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
            <input
              type="text"
              required
              value={addrLabel}
              onChange={(e) => setAddrLabel(e.target.value)}
              placeholder="Label (Home/Office)"
              className="px-3.5 py-2 text-sm border border-slate-300 rounded-xl"
            />
            <input
              type="text"
              required
              value={streetAddress}
              onChange={(e) => setStreetAddress(e.target.value)}
              placeholder="Street Address"
              className="sm:col-span-2 px-3.5 py-2 text-sm border border-slate-300 rounded-xl"
            />
            <div className="flex gap-2">
              <input
                type="text"
                required
                value={city}
                onChange={(e) => setCity(e.target.value)}
                placeholder="City"
                className="w-1/2 px-3 py-2 text-sm border border-slate-300 rounded-xl"
              />
              <input
                type="text"
                required
                value={postalCode}
                onChange={(e) => setPostalCode(e.target.value)}
                placeholder="Postal"
                className="w-1/2 px-3 py-2 text-sm border border-slate-300 rounded-xl"
              />
            </div>
          </div>
          <button
            type="submit"
            disabled={addingAddr}
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-slate-900 hover:bg-slate-800 disabled:opacity-60 text-white text-sm font-semibold"
          >
            <Plus className="w-4 h-4" />
            {addingAddr ? 'Adding...' : 'Add Address'}
          </button>
        </form>
      </div>
    </div>
  );
}
