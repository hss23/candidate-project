import { useEffect, useState } from 'react';
import { Button, Chip, Input, Label, Modal, TextField } from '@heroui/react';
import { apiGet, apiPost, formatMoney } from '../../lib/api';
import type { Order, StoreProduct, User } from '../../lib/types';
import { ErrorMessage, Loading } from '../../components/StatusMessage';

const MIN_QUANTITY = 1;
const MAX_QUANTITY = 999;

interface Props {
  id: number;
  currentUser: User;
  onClose: () => void;
  onOrderPlaced: (orderId: number) => void;
}

// Viewing a product and ordering it are one step, so they share a dialog over the catalog rather
// than taking the customer to a separate screen and back.
export default function StoreProductModal({ id, currentUser, onClose, onOrderPlaced }: Props) {
  const [product, setProduct] = useState<StoreProduct | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [quantity, setQuantity] = useState('1');
  const [placing, setPlacing] = useState(false);
  const [orderError, setOrderError] = useState<string | null>(null);

  const load = () => {
    setLoading(true);
    setLoadError(null);
    apiGet<StoreProduct>(`/api/store/products/${id}`)
      .then(setProduct)
      .catch((err: Error) => setLoadError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(load, [id]);

  const parsedQuantity = Number(quantity);
  const quantityIsValid =
    Number.isInteger(parsedQuantity) &&
    parsedQuantity >= MIN_QUANTITY &&
    parsedQuantity <= MAX_QUANTITY;

  const handlePlaceOrder = () => {
    if (!product || !quantityIsValid) return;
    setPlacing(true);
    setOrderError(null);
    apiPost<Order>('/api/orders', {
      userId: currentUser.id,
      productId: product.id,
      quantity: parsedQuantity,
    })
      .then((order) => onOrderPlaced(order.id))
      // Rejections the server owns land here: out of stock, or deleted mid-session.
      .catch((err: Error) => setOrderError(err.message))
      .finally(() => setPlacing(false));
  };

  const canOrder = Boolean(product?.inStock) && quantityIsValid && !placing;

  return (
    <Modal
      isOpen
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
    >
      <Modal.Backdrop>
        <Modal.Container size="lg">
          <Modal.Dialog>
            <Modal.CloseTrigger />
            <Modal.Header>
              <Modal.Heading>{product ? product.name : 'Product'}</Modal.Heading>
            </Modal.Header>

            <Modal.Body>
              {loading && <Loading />}
              {!loading && loadError && <ErrorMessage message={loadError} onRetry={load} />}

              {!loading && !loadError && product && (
                <div className="flex flex-col gap-4">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-default-500 text-sm">{product.category || '—'}</span>
                    {/* Availability only - the API never sends customers a stock count. */}
                    <Chip size="sm" color={product.inStock ? 'success' : 'danger'}>
                      <Chip.Label>{product.inStock ? 'In stock' : 'Out of stock'}</Chip.Label>
                    </Chip>
                  </div>

                  <div>
                    <p className="text-sm text-default-500">Description</p>
                    <p>{product.description || '—'}</p>
                  </div>

                  <div>
                    <p className="text-sm text-default-500">Price</p>
                    <p className="font-medium">{formatMoney(product.price)}</p>
                  </div>

                  <div className="border-t border-default-200 pt-4 flex flex-col gap-3">
                    {!product.inStock && (
                      <p className="text-sm text-default-500">
                        This product is currently unavailable and cannot be ordered.
                      </p>
                    )}

                    <div className="flex items-end gap-4">
                      {/* A quantity is at most three digits, so the field is sized to its content
                          instead of stretching across the dialog. */}
                      <div className="w-28 shrink-0">
                        <TextField isDisabled={!product.inStock}>
                          <Label>Quantity</Label>
                          <Input
                            type="number"
                            min={MIN_QUANTITY}
                            max={MAX_QUANTITY}
                            value={quantity}
                            onChange={(e) => setQuantity(e.target.value)}
                          />
                        </TextField>
                      </div>

                      {quantityIsValid && product.inStock && (
                        <div className="pb-2">
                          <p className="text-xs text-default-500">Total</p>
                          <p className="font-semibold">
                            {formatMoney(product.price * parsedQuantity)}
                          </p>
                        </div>
                      )}
                    </div>

                    {!quantityIsValid && quantity !== '' && (
                      <p className="text-sm text-danger-600">
                        Quantity must be a whole number between {MIN_QUANTITY} and {MAX_QUANTITY}.
                      </p>
                    )}

                    <p className="text-sm text-default-500">
                      Ordering as <span className="font-medium">{currentUser.name}</span>
                    </p>

                    {orderError && <ErrorMessage message={orderError} />}
                  </div>
                </div>
              )}
            </Modal.Body>

            <Modal.Footer>
              <Button variant="outline" onPress={onClose}>
                Close
              </Button>
              <Button variant="primary" isDisabled={!canOrder} onPress={handlePlaceOrder}>
                {placing ? 'Placing…' : 'Place Order'}
              </Button>
            </Modal.Footer>
          </Modal.Dialog>
        </Modal.Container>
      </Modal.Backdrop>
    </Modal>
  );
}
