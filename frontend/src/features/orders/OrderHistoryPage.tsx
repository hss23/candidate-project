import { useEffect, useState } from 'react';
import { Chip, Table } from '@heroui/react';
import { apiGet, formatDate, formatMoney } from '../../lib/api';
import type { Order, User } from '../../lib/types';
import { EmptyMessage, ErrorMessage, Loading } from '../../components/StatusMessage';

interface Props {
  currentUser: User;
  onSelectOrder: (id: number) => void;
  /** Changes when an order is cancelled, so the status here stays current. */
  refreshKey: number;
}

export default function OrderHistoryPage({ currentUser, onSelectOrder, refreshKey }: Props) {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = () => {
    setLoading(true);
    setError(null);
    // Customers see their own orders, so the current user is passed as a filter.
    apiGet<Order[]>(`/api/orders?userId=${currentUser.id}`)
      .then(setOrders)
      .catch((err: Error) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(load, [currentUser.id, refreshKey]);

  return (
    <div>
      <div className="mb-4">
        <h1 className="text-2xl font-semibold">My Orders</h1>
        <p className="text-default-500 text-sm">Orders placed by {currentUser.name}.</p>
      </div>

      {loading && <Loading label="Loading orders…" />}
      {!loading && error && <ErrorMessage message={error} onRetry={load} />}
      {!loading && !error && orders.length === 0 && (
        <EmptyMessage message="No orders yet. Place one from the catalog." />
      )}

      {!loading && !error && orders.length > 0 && (
        <Table>
          <Table.ScrollContainer>
            <Table.Content aria-label="Order history table">
              <Table.Header>
                <Table.Column isRowHeader>ORDER</Table.Column>
                <Table.Column>PRODUCT</Table.Column>
                <Table.Column>QUANTITY</Table.Column>
                <Table.Column>TOTAL</Table.Column>
                <Table.Column>STATUS</Table.Column>
                <Table.Column>PLACED</Table.Column>
              </Table.Header>
              <Table.Body>
                {orders.map((order) => (
                  <Table.Row
                    key={order.id}
                    className="cursor-pointer"
                    onAction={() => onSelectOrder(order.id)}
                  >
                    <Table.Cell>#{order.id}</Table.Cell>
                    <Table.Cell className="font-medium">{order.productName}</Table.Cell>
                    <Table.Cell>{order.quantity}</Table.Cell>
                    <Table.Cell>{formatMoney(order.totalAmount)}</Table.Cell>
                    <Table.Cell>
                      <Chip size="sm" color={order.status === 'CREATED' ? 'success' : 'danger'}>
                        <Chip.Label>{order.status}</Chip.Label>
                      </Chip>
                    </Table.Cell>
                    <Table.Cell className="text-default-500">
                      {formatDate(order.createdAt)}
                    </Table.Cell>
                  </Table.Row>
                ))}
              </Table.Body>
            </Table.Content>
          </Table.ScrollContainer>
        </Table>
      )}
    </div>
  );
}
