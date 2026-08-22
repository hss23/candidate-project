import { useEffect, useState } from 'react';
import { Button, Card, Chip } from '@heroui/react';
import { apiGet, formatMoney } from '../../lib/api';
import type { StoreProduct } from '../../lib/types';
import { EmptyMessage, ErrorMessage, Loading } from '../../components/StatusMessage';

interface Props {
  onSelectProduct: (id: number) => void;
  /** Changes when an order is placed or cancelled, so availability here stays current. */
  refreshKey: number;
}

export default function CatalogPage({ onSelectProduct, refreshKey }: Props) {
  const [products, setProducts] = useState<StoreProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = () => {
    setLoading(true);
    setError(null);
    apiGet<StoreProduct[]>('/api/store/products')
      .then(setProducts)
      .catch((err: Error) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(load, [refreshKey]);

  return (
    <div>
      <div className="mb-4">
        <h1 className="text-2xl font-semibold">Catalog</h1>
        <p className="text-default-500 text-sm">Browse products and place an order.</p>
      </div>

      {loading && <Loading label="Loading catalog…" />}
      {!loading && error && <ErrorMessage message={error} onRetry={load} />}
      {!loading && !error && products.length === 0 && (
        <EmptyMessage message="No products are available yet." />
      )}

      {!loading && !error && products.length > 0 && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {products.map((product) => (
            <Card key={product.id}>
              <Card.Header className="flex justify-between items-start gap-2">
                <Card.Title>{product.name}</Card.Title>
                {/* Availability only. The API never sends customers an exact stock count. */}
                <Chip size="sm" color={product.inStock ? 'success' : 'danger'}>
                  <Chip.Label>{product.inStock ? 'In stock' : 'Out of stock'}</Chip.Label>
                </Chip>
              </Card.Header>
              <Card.Content className="flex flex-col gap-3">
                <p className="text-default-500 text-sm line-clamp-2">
                  {product.description || 'No description provided.'}
                </p>
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-default-400 text-xs">{product.category || 'Uncategorised'}</p>
                    <p className="font-semibold">{formatMoney(product.price)}</p>
                  </div>
                  <Button size="sm" variant="primary" onPress={() => onSelectProduct(product.id)}>
                    View
                  </Button>
                </div>
              </Card.Content>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
