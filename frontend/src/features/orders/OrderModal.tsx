import { useEffect, useState } from 'react';
import { Button, Chip, Modal } from '@heroui/react';
import { apiGet, apiPost, formatDate, formatMoney } from '../../lib/api';
import type { Order } from '../../lib/types';
import { ErrorMessage, Loading } from '../../components/StatusMessage';

interface Props {
  id: number;
  /** Shown when the order was just placed rather than opened from the history list. */
  justPlaced?: boolean;
  onClose: () => void;
  /** Called after a cancellation, so the screen underneath can refetch. */
  onChanged: () => void;
}

export default function OrderModal({ id, justPlaced = false, onClose, onChanged }: Props) {
  const [order, setOrder] = useState<Order | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [cancelError, setCancelError] = useState<string | null>(null);

  const load = () => {
    setLoading(true);
    setLoadError(null);
    apiGet<Order>(`/api/orders/${id}`)
      .then(setOrder)
      .catch((err: Error) => setLoadError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(load, [id]);

  // Cancelling returns the updated order, so the response replaces local state directly.
  const handleCancel = () => {
    setCancelling(true);
    setCancelError(null);
    apiPost<Order>(`/api/orders/${id}/cancel`)
      .then((updated) => {
        setOrder(updated);
        onChanged();
      })
      .catch((err: Error) => setCancelError(err.message))
      .finally(() => setCancelling(false));
  };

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
              <Modal.Heading>{order ? `Order #${order.id}` : 'Order'}</Modal.Heading>
            </Modal.Header>

            <Modal.Body>
              {loading && <Loading />}
              {!loading && loadError && <ErrorMessage message={loadError} onRetry={load} />}

              {!loading && !loadError && order && (
                <div className="flex flex-col gap-4">
                  {justPlaced && order.status === 'CREATED' && (
                    <div className="border border-success-200 bg-success-50 text-success-700 rounded-lg p-3 text-sm">
                      Order placed. The stock has been reserved for you.
                    </div>
                  )}

                  <div className="flex items-center justify-between gap-2">
                    <div>
                      <p className="text-sm text-default-500">Product</p>
                      {/* Captured at order time, so it reads correctly even if the product changed. */}
                      <p className="font-medium">{order.productName}</p>
                    </div>
                    <Chip size="sm" color={order.status === 'CREATED' ? 'success' : 'danger'}>
                      <Chip.Label>{order.status}</Chip.Label>
                    </Chip>
                  </div>

                  <div className="grid grid-cols-3 gap-4">
                    <div>
                      <p className="text-sm text-default-500">Quantity</p>
                      <p className="font-medium">{order.quantity}</p>
                    </div>
                    <div>
                      <p className="text-sm text-default-500">Unit price</p>
                      <p className="font-medium">{formatMoney(order.unitPrice)}</p>
                    </div>
                    <div>
                      <p className="text-sm text-default-500">Total</p>
                      <p className="font-medium">{formatMoney(order.totalAmount)}</p>
                    </div>
                  </div>

                  <div>
                    <p className="text-sm text-default-500">Placed</p>
                    <p>{formatDate(order.createdAt)}</p>
                  </div>

                  {order.status === 'CREATED' && (
                    <p className="text-xs text-default-500">
                      Cancelling returns the reserved stock to inventory.
                    </p>
                  )}

                  {cancelError && <ErrorMessage message={cancelError} />}
                </div>
              )}
            </Modal.Body>

            <Modal.Footer>
              <Button variant="outline" onPress={onClose}>
                Close
              </Button>
              {order?.status === 'CREATED' && (
                <Button variant="primary" isDisabled={cancelling} onPress={handleCancel}>
                  {cancelling ? 'Cancelling…' : 'Cancel Order'}
                </Button>
              )}
            </Modal.Footer>
          </Modal.Dialog>
        </Modal.Container>
      </Modal.Backdrop>
    </Modal>
  );
}
