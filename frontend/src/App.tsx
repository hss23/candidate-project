import { useState } from 'react';
import AppLayout from './components/layout/AppLayout';
import ProductListPage from './features/products/ProductListPage';
import ProductDetailPage from './features/products/ProductDetailPage';
import CatalogPage from './features/store/CatalogPage';
import StoreProductModal from './features/store/StoreProductModal';
import OrderHistoryPage from './features/orders/OrderHistoryPage';
import OrderModal from './features/orders/OrderModal';
import type { User } from './lib/types';

// Authentication is out of scope, so the app ships with a fixed set of users and a switcher in
// the top bar. Whoever is selected is the customer that orders are placed for and listed by.
const USERS: User[] = [
  { id: 1, name: 'Alice Martin', email: 'alice@marketnode.com' },
  { id: 2, name: 'Bob Chen', email: 'bob@marketnode.com' },
  { id: 3, name: 'Carol Smith', email: 'carol@marketnode.com' },
];

// Navigation is a plain tagged union rather than a router: a handful of screens, no URLs to
// share, and no extra dependency.
//
// Pages and overlays are tracked separately. Browsing a product and reading an order are steps
// within a list rather than destinations of their own, so they open as dialogs and the list
// stays put underneath - which is what lets a customer look at several products in a row without
// losing their place in the catalog.
type View =
  | { kind: 'ims-products' }
  | { kind: 'ims-product'; id: number }
  | { kind: 'store-catalog' }
  | { kind: 'orders' };

type Overlay =
  | { kind: 'store-product'; id: number }
  | { kind: 'order'; id: number; justPlaced: boolean };

// Which sidebar entry stays highlighted for a given page.
const SIDEBAR_KEY: Record<View['kind'], string> = {
  'ims-products': 'products',
  'ims-product': 'products',
  'store-catalog': 'catalog',
  orders: 'orders',
};

const VIEW_FOR_SIDEBAR_KEY: Record<string, View> = {
  products: { kind: 'ims-products' },
  catalog: { kind: 'store-catalog' },
  orders: { kind: 'orders' },
};

function App() {
  const [view, setView] = useState<View>({ kind: 'store-catalog' });
  const [overlay, setOverlay] = useState<Overlay | null>(null);
  const [currentUser, setCurrentUser] = useState<User>(USERS[0]);

  // Ordering and cancelling both change what the page underneath should show - stock in the
  // catalog, status in the history. Bumping this makes that page refetch when it matters.
  const [dataVersion, setDataVersion] = useState(0);
  const refreshUnderlyingPage = () => setDataVersion((version) => version + 1);

  const navigate = (next: View) => {
    setOverlay(null);
    setView(next);
  };

  const content = (() => {
    switch (view.kind) {
      case 'ims-product':
        return (
          <ProductDetailPage
            id={view.id}
            onBack={() => navigate({ kind: 'ims-products' })}
            onDeleted={() => navigate({ kind: 'ims-products' })}
          />
        );
      case 'store-catalog':
        return (
          <CatalogPage
            refreshKey={dataVersion}
            onSelectProduct={(id) => setOverlay({ kind: 'store-product', id })}
          />
        );
      case 'orders':
        return (
          <OrderHistoryPage
            currentUser={currentUser}
            refreshKey={dataVersion}
            onSelectOrder={(id) => setOverlay({ kind: 'order', id, justPlaced: false })}
          />
        );
      case 'ims-products':
      default:
        return (
          <ProductListPage onSelectProduct={(id) => navigate({ kind: 'ims-product', id })} />
        );
    }
  })();

  return (
    <AppLayout
      currentUser={currentUser}
      users={USERS}
      onUserChange={setCurrentUser}
      sidebarActive={SIDEBAR_KEY[view.kind]}
      onNavigate={(key) => {
        const next = VIEW_FOR_SIDEBAR_KEY[key];
        if (next) navigate(next);
      }}
    >
      {content}

      {overlay?.kind === 'store-product' && (
        <StoreProductModal
          id={overlay.id}
          currentUser={currentUser}
          onClose={() => setOverlay(null)}
          onOrderPlaced={(orderId) => {
            // Hand straight over to the order dialog, so the customer sees the result of what
            // they just did without being moved off the catalog.
            setOverlay({ kind: 'order', id: orderId, justPlaced: true });
            refreshUnderlyingPage();
          }}
        />
      )}

      {overlay?.kind === 'order' && (
        <OrderModal
          id={overlay.id}
          justPlaced={overlay.justPlaced}
          onClose={() => setOverlay(null)}
          onChanged={refreshUnderlyingPage}
        />
      )}
    </AppLayout>
  );
}

export default App;
