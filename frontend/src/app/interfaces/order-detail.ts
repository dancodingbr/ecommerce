export interface OrderLineItem {
  productId: string;
  productName: string;
  imageUrl: string;
  price: number;
  quantity: number;
}

export interface OrderDetail {
  orderId: string;
  orderReference: string;
  orderDate: string;
  status: string;
  total: number;
  items: OrderLineItem[];
}
