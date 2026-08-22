// Categories from the functional spec. The API speaks these exact strings.
export const CATEGORIES = [
  'Electronics',
  'Clothing',
  'Home & Garden',
  'Sports',
  'Books',
  'Other',
] as const;

export type Category = (typeof CATEGORIES)[number];

/** A product as the IMS sees it, stock count included. */
export interface Product {
  id: number;
  name: string;
  description: string | null;
  category: Category | null;
  price: number;
  stock: number;
  createdAt: string | null;
  updatedAt: string | null;
}

/**
 * A product as the storefront sees it. Note there is no stock count: the API deliberately
 * exposes only availability to customers.
 */
export interface StoreProduct {
  id: number;
  name: string;
  description: string | null;
  category: Category | null;
  price: number;
  inStock: boolean;
}

export type OrderStatus = 'CREATED' | 'CANCELLED';

export interface Order {
  id: number;
  status: OrderStatus;
  userId: number;
  productId: number;
  /** Captured when the order was placed, so it survives later edits to the product. */
  productName: string;
  quantity: number;
  unitPrice: number;
  totalAmount: number;
  createdAt: string;
}

export interface User {
  id: number;
  name: string;
  email: string;
}
