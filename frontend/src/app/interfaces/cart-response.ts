import { CartItemResponse } from "./cart-item-response";

export interface CartResponse {
  userId: string;
  items: CartItemResponse[];
  totalPrice: number;
}
