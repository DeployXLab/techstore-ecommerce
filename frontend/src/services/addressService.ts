import apiClient from './apiClient';
import type { Address, AddressPayload } from '../types';

export const addressService = {
  async getMyAddresses(): Promise<Address[]> {
    const { data } = await apiClient.get<Address[]>('/addresses');
    return data;
  },

  async createAddress(payload: AddressPayload): Promise<Address> {
    const { data } = await apiClient.post<Address>('/addresses', payload);
    return data;
  },

  async updateAddress(addressId: number, payload: AddressPayload): Promise<Address> {
    const { data } = await apiClient.put<Address>(`/addresses/${addressId}`, payload);
    return data;
  },

  async deleteAddress(addressId: number): Promise<void> {
    await apiClient.delete(`/addresses/${addressId}`);
  },
};
