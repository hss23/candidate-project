import { useEffect, useState } from 'react';
import { Button, Chip, Table } from '@heroui/react';
import AddProductModal from './AddProductModal';
import { apiGet, formatMoney } from '../../lib/api';
import type { Product } from '../../lib/types';
import { EmptyMessage, ErrorMessage, Loading } from '../../components/StatusMessage';

interface Props {
  onSelectProduct: (id: number) => void;
}

export default function ProductListPage({ onSelectProduct }: Props) {
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isAddOpen, setAddOpen] = useState(false);

  const loadProducts = () => {
    setLoading(true);
    setError(null);
    apiGet<Product[]>('/api/products')
      .then(setProducts)
      .catch((err: Error) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(loadProducts, []);

  return (
    <div>
      <div className="flex justify-between items-center mb-4">
        <div>
          <h1 className="text-2xl font-semibold">Products</h1>
          <p className="text-default-500 text-sm">Manage the catalog and stock levels.</p>
        </div>
        <Button variant="primary" onPress={() => setAddOpen(true)}>
          + Add Product
        </Button>
      </div>

      {loading && <Loading label="Loading products…" />}
      {!loading && error && <ErrorMessage message={error} onRetry={loadProducts} />}
      {!loading && !error && products.length === 0 && (
        <EmptyMessage message="No products yet. Add one to get started." />
      )}

      {!loading && !error && products.length > 0 && (
        <Table>
          <Table.ScrollContainer>
            <Table.Content aria-label="Products table">
              <Table.Header>
                <Table.Column isRowHeader>ID</Table.Column>
                <Table.Column>NAME</Table.Column>
                <Table.Column>CATEGORY</Table.Column>
                <Table.Column>DESCRIPTION</Table.Column>
                <Table.Column>PRICE</Table.Column>
                <Table.Column>STOCK</Table.Column>
              </Table.Header>
              <Table.Body>
                {products.map((product) => (
                  <Table.Row
                    key={product.id}
                    className="cursor-pointer"
                    onAction={() => onSelectProduct(product.id)}
                  >
                    <Table.Cell>{product.id}</Table.Cell>
                    <Table.Cell className="font-medium">{product.name}</Table.Cell>
                    <Table.Cell>{product.category || '—'}</Table.Cell>
                    <Table.Cell className="text-default-500">
                      {product.description || '—'}
                    </Table.Cell>
                    <Table.Cell>{formatMoney(product.price)}</Table.Cell>
                    <Table.Cell>
                      {/* Staff see exact counts here; the storefront never does. */}
                      <Chip size="sm" color={product.stock > 0 ? 'success' : 'danger'}>
                        <Chip.Label>{product.stock}</Chip.Label>
                      </Chip>
                    </Table.Cell>
                  </Table.Row>
                ))}
              </Table.Body>
            </Table.Content>
          </Table.ScrollContainer>
        </Table>
      )}

      <AddProductModal
        isOpen={isAddOpen}
        onClose={() => setAddOpen(false)}
        onCreated={() => {
          setAddOpen(false);
          loadProducts();
        }}
      />
    </div>
  );
}
